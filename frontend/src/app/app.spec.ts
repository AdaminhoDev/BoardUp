import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { provideZoneChangeDetection } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';

import { App } from './app';
import { routes } from './app.routes';

describe('App', () => {
  let router: Router;

  beforeEach(() => {
    sessionStorage.clear();
    TestBed.configureTestingModule({
      imports: [App],
      providers: [
        provideZoneChangeDetection(),
        provideRouter(routes),
        provideHttpClient(),
        provideHttpClientTesting(),
      ],
    });
    router = TestBed.inject(Router);
  });

  afterEach(() => sessionStorage.clear());

  async function open(url: string): Promise<HTMLElement> {
    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();
    await router.navigateByUrl(url);
    fixture.detectChanges();
    return fixture.nativeElement;
  }

  for (const url of ['/', '/dashboard', '/projects/1', '/projects/1/boards/2']) {
    it(`redirects an anonymous visitor from ${url} to the login page`, async () => {
      const element = await open(url);

      expect(router.url).toBe('/login');
      expect(element.querySelector('app-login')).not.toBeNull();
    });
  }

  it('lets an authenticated user reach the dashboard', async () => {
    sessionStorage.setItem('auth_token', 'token');

    const element = await open('/');

    expect(router.url).toBe('/dashboard');
    expect(element.querySelector('app-dashboard')).not.toBeNull();
  });

  it('shows the register page without authentication', async () => {
    const element = await open('/register');

    expect(router.url).toBe('/register');
    expect(element.querySelector('app-register')).not.toBeNull();
  });
});
