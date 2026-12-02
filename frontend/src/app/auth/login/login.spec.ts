import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideZoneChangeDetection } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';

import { LoginComponent } from './login';

describe('LoginComponent', () => {
  const API = 'http://localhost:8080/api/auth/login';
  const credentials = { email: 'adam@test.com', password: 'secret' };

  let fixture: ComponentFixture<LoginComponent>;
  let element: HTMLElement;
  let http: HttpTestingController;

  beforeEach(() => {
    sessionStorage.clear();
    TestBed.configureTestingModule({
      imports: [LoginComponent],
      providers: [
        provideZoneChangeDetection(),
        provideRouter([]),
        provideHttpClient(),
        provideHttpClientTesting(),
      ],
    });
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(LoginComponent);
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

  function submit(values: typeof credentials) {
    for (const [name, value] of Object.entries(values)) {
      const input = element.querySelector<HTMLInputElement>(`[formControlName="${name}"]`)!;
      input.value = value;
      input.dispatchEvent(new Event('input'));
    }
    submitButton().click();
    fixture.detectChanges();
  }

  it('sends nothing for an empty form', () => {
    submit({ email: '', password: '' });
    http.expectNone(API);
  });

  it('sends nothing for a malformed email', () => {
    submit({ ...credentials, email: 'adam' });
    http.expectNone(API);
  });

  it('sends nothing without a password', () => {
    submit({ ...credentials, password: '' });
    http.expectNone(API);
  });

  it('stores the session and opens the dashboard on success', () => {
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);

    submit(credentials);
    expect(submitButton().disabled).toBe(true);

    const call = http.expectOne(API);
    expect(call.request.method).toBe('POST');
    expect(call.request.body).toEqual(credentials);
    call.flush({ token: 'jwt', username: 'Adam', email: credentials.email });

    expect(sessionStorage.getItem('auth_token')).toBe('jwt');
    expect(navigate).toHaveBeenCalledWith(['/dashboard']);
  });

  it('reports wrong credentials on HTTP 401', () => {
    expectFailure(401, 'Email ou mot de passe incorrect');
  });

  it('reports a generic error on HTTP 500', () => {
    expectFailure(500, 'Une erreur est survenue');
  });

  function expectFailure(status: number, message: string) {
    submit(credentials);
    http.expectOne(API).flush(null, { status, statusText: 'Error' });
    fixture.detectChanges();

    expect(element.querySelector('.error-message')?.textContent).toBe(message);
    expect(submitButton().disabled).toBe(false);
    expect(sessionStorage.getItem('auth_token')).toBeNull();
  }
});
