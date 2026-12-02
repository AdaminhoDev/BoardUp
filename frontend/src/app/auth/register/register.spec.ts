import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideZoneChangeDetection } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';

import { RegisterComponent } from './register';

describe('RegisterComponent', () => {
  const API = 'http://localhost:8080/api/auth/register';
  const account = { username: 'Adam', email: 'adam@test.com', password: 'secret' };

  let fixture: ComponentFixture<RegisterComponent>;
  let element: HTMLElement;
  let http: HttpTestingController;

  beforeEach(() => {
    sessionStorage.clear();
    TestBed.configureTestingModule({
      imports: [RegisterComponent],
      providers: [
        provideZoneChangeDetection(),
        provideRouter([]),
        provideHttpClient(),
        provideHttpClientTesting(),
      ],
    });
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(RegisterComponent);
    element = fixture.nativeElement;
    fixture.detectChanges();
  });

  afterEach(() => {
    http.verify();
    sessionStorage.clear();
  });

  function submitButton(): HTMLButtonElement {
    return element.querySelector<HTMLButtonElement>('button[type="submit"]')!;
  }

  function submit(values: typeof account) {
    for (const [name, value] of Object.entries(values)) {
      const input = element.querySelector<HTMLInputElement>(`[formControlName="${name}"]`)!;
      input.value = value;
      input.dispatchEvent(new Event('input'));
    }
    submitButton().click();
    fixture.detectChanges();
  }

  it('sends nothing without a username', () => {
    submit({ ...account, username: '' });
    http.expectNone(API);
  });

  it('sends nothing for a malformed email', () => {
    submit({ ...account, email: 'adam' });
    http.expectNone(API);
  });

  it('sends nothing for a password under 6 characters', () => {
    submit({ ...account, password: '12345' });
    http.expectNone(API);
  });

  it('stores the session and opens the dashboard on success', () => {
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);

    submit(account);
    expect(submitButton().disabled).toBe(true);

    const call = http.expectOne(API);
    expect(call.request.method).toBe('POST');
    expect(call.request.body).toEqual(account);
    call.flush({ token: 'jwt', username: account.username, email: account.email });

    expect(sessionStorage.getItem('auth_token')).toBe('jwt');
    expect(navigate).toHaveBeenCalledWith(['/dashboard']);
  });

  it('reports an already used email on HTTP 400', () => {
    expectFailure(400, 'Cet email est déjà utilisé');
  });

  it('reports a generic error on HTTP 500', () => {
    expectFailure(500, 'Une erreur est survenue');
  });

  function expectFailure(status: number, message: string) {
    submit(account);
    http.expectOne(API).flush(null, { status, statusText: 'Error' });
    fixture.detectChanges();

    expect(element.querySelector('.error-message')?.textContent).toBe(message);
    expect(submitButton().disabled).toBe(false);
    expect(sessionStorage.getItem('auth_token')).toBeNull();
  }
});
