import React from 'react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { cleanup, fireEvent, render, screen, waitFor, within } from '@testing-library/react';
import { App, Login, Transfer, Loans, Profile, Provision } from '../src/main.jsx';

const user={id:'11111111-1111-4111-8111-111111111111',email:'customer@example.test',role:'CUSTOMER'};
const recipient='22222222-2222-4222-8222-222222222222';
const profile={fullName:'Test Customer',phone:'0770000000',address:'Test address',monthlyIncome:95000};
const response=(data,status=200)=>({ok:status>=200&&status<300,status,text:async()=>JSON.stringify(data)});
const error=(message,status)=>Object.assign(new Error(message),{status});
const change=(label,value)=>fireEvent.change(screen.getByLabelText(label),{target:{value}});
const click=(name)=>fireEvent.click(screen.getByRole('button',{name}));
const reload=()=>vi.fn().mockResolvedValue(undefined);
function login(){change('Email address',user.email);change('Password','test-only-password');click(/Sign in →/);}
afterEach(()=>{cleanup();vi.unstubAllGlobals();vi.restoreAllMocks();});

describe('ApexBank failure and empty-state regression tests',()=>{
  it('handles a newly registered customer with no profile or bank account and a failed history request',async()=>{
    vi.stubGlobal('fetch',vi.fn(async(path)=>{
      switch(path){
        case '/api/auth/login': return response({accessToken:'test-token',user});
        case '/api/customers/me': return response({message:'No profile'},404);
        case '/api/payments/me/account': return response({message:'No account'},404);
        case '/api/payments/transactions': return response({detail:'History unavailable'},503);
        default: return response([]);
      }
    }));
    render(<App/>);login();
    await screen.findByText(/No bank account yet/);
    expect(screen.getByText(/Transaction history unavailable/)).toBeTruthy();
    expect(screen.getByText(/transactions: History unavailable/)).toBeTruthy();
    click('Create profile');
    expect(screen.getByRole('button',{name:'Save profile'}).disabled).toBe(false);
    fireEvent.click(within(screen.getByRole('navigation')).getByRole('button',{name:/Transfers/}));
    expect(screen.getByRole('button',{name:/Send payment/}).disabled).toBe(true);
    fireEvent.click(within(screen.getByRole('navigation')).getByRole('button',{name:/Loans/}));
    expect(screen.getByRole('button',{name:'Submit application'}).disabled).toBe(true);
    fireEvent.click(within(screen.getByRole('navigation')).getByRole('button',{name:/Notifications/}));
    expect(screen.getByText(/No notifications yet/)).toBeTruthy();
    fireEvent.click(within(screen.getByRole('navigation')).getByRole('button',{name:/Overview/}));
    click(/Make a transfer/);
    expect(screen.getByRole('heading',{name:'Send money'})).toBeTruthy();
  });
  it('reports malformed and missing-session login responses without granting access',async()=>{
    const fetchMock=vi.fn()
      .mockResolvedValueOnce({ok:true,status:200,text:async()=>'<html>invalid</html>'})
      .mockResolvedValueOnce(response({user}))
      .mockResolvedValueOnce(response({},500));
    vi.stubGlobal('fetch',fetchMock);render(<App/>);login();
    await screen.findByText('Unexpected API response');click(/Sign in →/);
    await screen.findByText('Login response missing session');click(/Sign in →/);
    await screen.findByText('Request failed (HTTP 500)');
    expect(screen.queryByRole('navigation')).toBeNull();
    expect(fetchMock).toHaveBeenCalledTimes(3);
  });
  it('creates a missing profile with POST, and reports a failed save',async()=>{
    const call=vi.fn().mockRejectedValueOnce(error('Profile not saved',400)).mockResolvedValueOnce(profile);
    const refresh=reload();render(<Profile data={{}} errors={{profile:{status:404}}} user={user} call={call} refresh={refresh}/>);
    change('Full name',profile.fullName);change('Phone',profile.phone);change('Address',profile.address);change('Declared monthly income (LKR)','95000');
    click('Save profile');await screen.findByText('Profile not saved');
    expect(refresh).not.toHaveBeenCalled();click('Save profile');await screen.findByText('Profile saved.');
    expect(call).toHaveBeenLastCalledWith('/customers','POST',profile);expect(refresh).toHaveBeenCalledTimes(1);
  });
  it('blocks changed transfer details after uncertain failure and permits a fresh key after definitive rejection',async()=>{
    const call=vi.fn().mockRejectedValueOnce(new Error('Network unavailable')).mockRejectedValueOnce(error('Insufficient funds',409)).mockResolvedValueOnce({id:'new-reference',senderId:user.id,recipientId:recipient,amount:200,status:'COMPLETED'});
    render(<Transfer data={{account:{balance:7000}}} call={call} refresh={reload()}/>);
    change('Recipient user ID (UUID)',recipient);change('Amount (LKR)','500');click(/Send payment/);await screen.findByText(/outcome uncertain/);
    change('Amount (LKR)','200');click(/Send payment/);await screen.findByText(/An unresolved transfer exists/);expect(call).toHaveBeenCalledTimes(1);
    change('Amount (LKR)','500');click(/Send payment/);await screen.findByText('Insufficient funds');
    expect(call.mock.calls[0][3]['Idempotency-Key']).toBe(call.mock.calls[1][3]['Idempotency-Key']);
    change('Amount (LKR)','200');click(/Send payment/);await screen.findByText('new-reference');
    expect(call.mock.calls[2][3]['Idempotency-Key']).not.toBe(call.mock.calls[1][3]['Idempotency-Key']);
  });
  it('handles loan service failure and renders a rejected decision without a repayment link',async()=>{
    const rejected={id:'rejected-loan',purpose:'Education',amount:120000,termMonths:12,status:'REJECTED',monthlyInstallment:11200,totalRepayment:134400,reason:'Demo eligibility rejected'};
    const call=vi.fn().mockRejectedValueOnce(error('Customer service unavailable',503)).mockResolvedValueOnce(rejected);
    const refresh=reload();render(<Loans data={{profile,loans:[rejected]}} call={call} refresh={refresh}/>);
    expect(screen.queryByRole('button',{name:'View'})).toBeNull();
    click('Submit application');await screen.findByText(/Customer service unavailable/);expect(refresh).not.toHaveBeenCalled();
    click('Submit application');await screen.findByText('Demo eligibility rejected');expect(refresh).toHaveBeenCalledTimes(1);
  });
  it('reports account provisioning failure and filters out non-customer users',async()=>{
    const admin={id:'admin-id',email:'admin@example.test',role:'ADMIN'};
    const call=vi.fn().mockRejectedValue(error('Account already exists',409));render(<Provision data={{users:[user,admin]}} call={call}/>);
    expect(screen.queryByRole('option',{name:admin.email})).toBeNull();change('Registered customer',user.id);click('Create demo account');
    await screen.findByText('Account already exists');expect(screen.queryByText(/Account created:/)).toBeNull();
    expect(call).toHaveBeenCalledWith('/payments/admin/accounts','POST',{userId:user.id,initialBalance:0});
  });
});
