import React from 'react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { cleanup, fireEvent, render, screen, within } from '@testing-library/react';
import { App } from '../src/main.jsx';

const customer = {id:'11111111-1111-4111-8111-111111111111',email:'customer@example.test',role:'CUSTOMER'};
const admin = {id:'22222222-2222-4222-8222-222222222222',email:'admin@example.test',role:'ADMIN'};
const profile = {userId:customer.id,fullName:'Test Customer',phone:'0770000000',address:'Test address',monthlyIncome:95000};
const sent = {id:'sent-reference',senderId:customer.id,recipientId:admin.id,amount:500,status:'COMPLETED',createdAt:'2026-12-11T00:00:00Z'};
const received = {...sent,id:'received-reference',senderId:admin.id,recipientId:customer.id,amount:1200};
const reply = (data,status=200) => ({ok:status>=200&&status<300,status,text:async()=>JSON.stringify(data)});
function signIn(user) {
  fireEvent.change(screen.getByLabelText('Email address'),{target:{value:user.email}});
  fireEvent.change(screen.getByLabelText('Password'),{target:{value:'test-only-password'}});
  fireEvent.click(screen.getByRole('button',{name:/Sign in →/}));
}
function navigate(name) {
  fireEvent.click(within(screen.getByRole('navigation')).getByRole('button',{name:new RegExp(name)}));
}
afterEach(()=>{cleanup();vi.unstubAllGlobals();vi.restoreAllMocks();});

describe('ApexBank navigation and authorization regression tests',()=>{
  it('filters transactions, retrieves a receipt, opens notifications and profile',async()=>{
    const fetchMock=vi.fn(async(path,options)=>{
      if(path==='/api/auth/login') return reply({accessToken:'test-token',expiresIn:900,user:customer});
      expect(options.headers.Authorization).toBe('Bearer test-token');
      switch(path){
        case '/api/customers/me': return reply(profile);
        case '/api/payments/me/account': return reply({balance:7000,currency:'LKR'});
        case '/api/payments/transactions': return reply([sent,received]);
        case '/api/payments/transactions/sent-reference': return reply(sent);
        case '/api/notifications/me': return reply([{id:'n1',eventType:'PAYMENT_COMPLETED',message:'Test payment notification',createdAt:sent.createdAt},{id:'n2',eventType:'LOAN_REJECTED',message:'Test rejected loan'},{id:'n3',eventType:'LOAN_APPROVED',message:'Test approved loan'}]);
        case '/api/loans/me': return reply([]);
        default: return reply({message:'Unexpected request'},404);
      }
    });
    vi.stubGlobal('fetch',fetchMock);
    render(<App/>);signIn(customer);await screen.findByText('Hello, Test Customer');
    navigate('Transactions');
    await screen.findByRole('heading',{name:'Transaction history'});
    expect(screen.getAllByRole('button',{name:'View'})).toHaveLength(2);
    fireEvent.change(screen.getByLabelText('Direction'),{target:{value:'Sent'}});
    expect(screen.getAllByRole('button',{name:'View'})).toHaveLength(1);
    fireEvent.click(screen.getByRole('button',{name:'View'}));await screen.findByText('sent-reference');
    fireEvent.change(screen.getByLabelText('Direction'),{target:{value:'Received'}});
    expect(screen.getAllByRole('button',{name:'View'})).toHaveLength(1);
    fireEvent.change(screen.getByLabelText('Search transactions'),{target:{value:'not-a-transaction'}});
    expect(screen.getByText('No records available.')).toBeTruthy();
    navigate('Notifications');await screen.findByText('Test payment notification');
    expect(screen.getByText('Test rejected loan')).toBeTruthy();
    expect(screen.getByText('Test approved loan')).toBeTruthy();
    navigate('Profile');await screen.findByDisplayValue('Test Customer');
    navigate('Transfers');await screen.findByRole('heading',{name:'Send money'});
    navigate('Loans');await screen.findByRole('heading',{name:'Apply for a loan'});
  });
  it('loads admin-only data and navigates to account provisioning',async()=>{
    const fetchMock=vi.fn(async(path,options)=>{
      if(path==='/api/auth/login') return reply({accessToken:'admin-test-token',expiresIn:900,user:admin});
      expect(options.headers.Authorization).toBe('Bearer admin-test-token');
      switch(path){
        case '/api/auth/admin/users': return reply([customer,admin]);
        case '/api/customers/admin/list': return reply([profile]);
        case '/api/loans/admin/list': return reply([{id:'loan-1',userId:customer.id,purpose:'Education',amount:60000,status:'APPROVED'}]);
        case '/api/notifications/admin/list': return reply([{id:'n1',userId:customer.id,message:'Test admin notification'}]);
        case '/api/loans/admin/circuit': return reply({customerService:'CLOSED'});
        default: return reply({message:'Unexpected request'},404);
      }
    });
    vi.stubGlobal('fetch',fetchMock);render(<App/>);signIn(admin);
    await screen.findByText('Test admin notification');
    expect(screen.getByText('CLOSED')).toBeTruthy();
    expect(within(screen.getByRole('navigation')).queryByRole('button',{name:/Transfers/})).toBeNull();
    navigate('Provision account');await screen.findByRole('heading',{name:'Provision a demo account'});
    navigate('Administration');await screen.findByText('Test admin notification');
  });
  it('clears the session after an authenticated API returns 401',async()=>{
    let expired=false;
    const fetchMock=vi.fn(async(path)=>{
      if(path==='/api/auth/login') return reply({accessToken:'test-token',expiresIn:900,user:customer});
      if(expired) return reply({message:'Expired token'},401);
      if(path==='/api/customers/me') return reply(profile);
      if(path==='/api/payments/me/account') return reply({balance:7000,currency:'LKR'});
      return reply([]);
    });
    vi.stubGlobal('fetch',fetchMock);render(<App/>);signIn(customer);await screen.findByText('Hello, Test Customer');
    expired=true;fireEvent.click(screen.getByRole('button',{name:/Refresh/}));
    await screen.findByRole('heading',{name:'Sign in to your account'});
  });
});
