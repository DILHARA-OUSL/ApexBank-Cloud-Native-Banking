import React from 'react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { App, Login, Transfer, Loans, Profile, Provision } from '../src/main.jsx';

const user = {id:'11111111-1111-4111-8111-111111111111', email:'customer@example.test', role:'CUSTOMER'};
const recipient = '22222222-2222-4222-8222-222222222222';
const profile = {fullName:'Test Customer',phone:'0770000000',address:'Test address',monthlyIncome:95000};
const refresh = () => vi.fn().mockResolvedValue(undefined);
const response = (body, status=200) => ({ok:status>=200&&status<300,status,text:async()=>JSON.stringify(body)});
const change = (label,value) => fireEvent.change(screen.getByLabelText(label),{target:{value}});
function clickSubmit(name) {
  const button=screen.getByRole('button',{name});
  expect(button.type).toBe('submit');
  expect(button.disabled).toBe(false);
  fireEvent.click(button);
}
afterEach(()=>{cleanup();vi.unstubAllGlobals();vi.restoreAllMocks();});

describe('ApexBank UI regression tests (mock APIs)',()=>{
  it('logs in, loads dashboard using Bearer authorization and logs out',async()=>{
    const fetchMock=vi.fn(async(path,options)=>{
      if(path==='/api/auth/login') return response({accessToken:'test-only-token',expiresIn:900,user});
      expect(options.headers.Authorization).toBe('Bearer test-only-token');
      if(path==='/api/customers/me') return response(profile);
      if(path==='/api/payments/me/account') return response({balance:7000,currency:'LKR'});
      return response([]);
    });
    vi.stubGlobal('fetch',fetchMock);
    render(<App/>);
    change('Email address',user.email);change('Password','Test-only-password');
    clickSubmit(/Sign in →/);
    await screen.findByText('Hello, Test Customer');
    expect(fetchMock).toHaveBeenCalledWith('/api/payments/me/account',expect.objectContaining({headers:expect.objectContaining({Authorization:'Bearer test-only-token'})}));
    fireEvent.click(screen.getByRole('button',{name:'Sign out'}));
    expect(screen.getByRole('heading',{name:'Sign in to your account'})).toBeTruthy();
  });
  it('registers without authenticating and reports login errors',async()=>{
    const fetchMock=vi.fn().mockResolvedValueOnce(response(user,201)).mockResolvedValueOnce(response({message:'Invalid credentials'},401));
    vi.stubGlobal('fetch',fetchMock);const onLogin=vi.fn();render(<Login onLogin={onLogin}/>);
    fireEvent.click(screen.getByRole('button',{name:/New customer/}));
    change('Email address',user.email);change('Password','Test-only-password');
    clickSubmit('Create account');
    await screen.findByText(/Registration successful/);
    change('Password','Wrong-password');clickSubmit(/Sign in →/);
    await screen.findByRole('alert');expect(screen.getByRole('alert').textContent).toContain('Invalid credentials');expect(onLogin).not.toHaveBeenCalled();
  });
  it('sends a payment with an idempotency key and displays the receipt',async()=>{
    const call=vi.fn().mockResolvedValue({id:'test-reference',senderId:user.id,recipientId:recipient,amount:500,status:'COMPLETED'});
    const reload=refresh();render(<Transfer data={{account:{balance:7000}}} call={call} refresh={reload}/>);
    change('Recipient user ID (UUID)',recipient);change('Amount (LKR)','500');clickSubmit(/Send payment/);
    await screen.findByText('test-reference');expect(call).toHaveBeenCalledWith('/payments/transfers','POST',{recipientId:recipient,amount:500},{'Idempotency-Key':expect.any(String)});expect(reload).toHaveBeenCalledTimes(1);
  });
  it('reuses the payment key after an uncertain network failure',async()=>{
    const call=vi.fn().mockRejectedValueOnce(new Error('Network error')).mockResolvedValueOnce({id:'retry-reference',senderId:user.id,recipientId:recipient,amount:500,status:'COMPLETED'});
    render(<Transfer data={{account:{balance:7000}}} call={call} refresh={refresh()}/>);
    change('Recipient user ID (UUID)',recipient);change('Amount (LKR)','500');clickSubmit(/Send payment/);
    await screen.findByText(/outcome uncertain/);clickSubmit(/Send payment/);await screen.findByText('retry-reference');
    expect(call.mock.calls[0][3]['Idempotency-Key']).toBe(call.mock.calls[1][3]['Idempotency-Key']);
  });
  it('submits a loan and views a repayment schedule without resubmitting',async()=>{
    const loan={id:'loan-1',amount:60000,termMonths:12,purpose:'Education',status:'APPROVED',monthlyInstallment:5600,totalRepayment:67200,reason:'Demo rule passed'};
    const call=vi.fn().mockResolvedValueOnce(loan).mockResolvedValueOnce([{number:1,dueDate:'2027-01-10',amount:5600}]);
    render(<Loans data={{profile,loans:[loan]}} call={call} refresh={refresh()}/>);
    change('Loan amount (LKR)','60000');clickSubmit('Submit application');await screen.findByText('Demo rule passed');
    expect(call).toHaveBeenCalledWith('/loans','POST',{amount:60000,termMonths:12,purpose:'Education'});
    const view=screen.getByRole('button',{name:'View'});expect(view.type).toBe('button');fireEvent.click(view);
    await screen.findByText('2027-01-10');expect(call).toHaveBeenLastCalledWith('/loans/loan-1/schedule');expect(call).toHaveBeenCalledTimes(2);
  });
  it('updates an existing profile through PUT',async()=>{
    const call=vi.fn().mockResolvedValue(profile);render(<Profile data={{profile}} errors={{}} user={user} call={call} refresh={refresh()}/>);
    change('Full name','Updated Test Customer');clickSubmit('Save profile');await screen.findByText('Profile saved.');
    expect(call).toHaveBeenCalledWith('/customers/me','PUT',{...profile,fullName:'Updated Test Customer'});
  });
  it('provisions an account through the admin form',async()=>{
    const call=vi.fn().mockResolvedValue({userId:user.id,balance:1000});render(<Provision data={{users:[user]}} call={call}/>);
    change('Registered customer',user.id);change('Initial simulated balance (LKR)','1000');clickSubmit('Create demo account');
    await screen.findByText(/Account created:/);expect(call).toHaveBeenCalledWith('/payments/admin/accounts','POST',{userId:user.id,initialBalance:1000});
  });
});
