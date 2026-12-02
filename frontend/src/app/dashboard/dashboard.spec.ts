import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideZoneChangeDetection } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';

import { ProjectResponse } from '../core/models/project.models';
import { Dashboard } from './dashboard';

describe('Dashboard', () => {
  const API = 'http://localhost:8080/api/projects';

  let harness: RouterTestingHarness;
  let component: Dashboard;
  let http: HttpTestingController;

  beforeEach(async () => {
    sessionStorage.clear();
    TestBed.configureTestingModule({
      providers: [
        provideZoneChangeDetection(),
        provideRouter([{ path: 'dashboard', component: Dashboard }]),
        provideHttpClient(),
        provideHttpClientTesting(),
      ],
    });
    http = TestBed.inject(HttpTestingController);
    harness = await RouterTestingHarness.create();
  });

  afterEach(() => http.verify());

  function project(id: number, name: string): ProjectResponse {
    return { id, name, description: '', ownerUsername: 'Adam', boardCount: 0, createdAt: '' };
  }

  async function open(projects: ProjectResponse[], query = '') {
    component = await harness.navigateByUrl(`/dashboard${query}`, Dashboard);
    http.expectOne(`${API}${query}`).flush(projects);
    harness.detectChanges();
  }

  function page(): HTMLElement {
    return harness.routeNativeElement!.parentElement!;
  }

  function names(): (string | undefined)[] {
    return [...page().querySelectorAll('mat-card-title')].map((title) => title.textContent?.trim());
  }

  it('lists the projects returned by the API', async () => {
    await open([project(1, 'Alpha'), project(2, 'Beta')]);

    expect(names()).toEqual(['Alpha', 'Beta']);
  });

  it('shows the empty state when there is no project', async () => {
    await open([]);

    expect(page().textContent).toContain("Aucun projet pour l'instant");
  });

  it('restores the search from the URL', async () => {
    await open([], '?search=alpha');

    expect(component.searchControl.value).toBe('alpha');
    expect(page().textContent).toContain('Aucun projet ne correspond');
  });

  it('debounces typing into a single request and updates the URL', async () => {
    const router = TestBed.inject(Router);
    await open([project(1, 'Alpha'), project(2, 'Beta')]);
    const navigate = vi.spyOn(router, 'navigate');

    component.searchControl.setValue('al');
    component.searchControl.setValue('alpha');
    expect(navigate).not.toHaveBeenCalled();

    await vi.waitFor(() => expect(router.url).toBe('/dashboard?search=alpha'));
    expect(navigate).toHaveBeenCalledTimes(1);
    http.expectOne(`${API}?search=alpha`).flush([project(1, 'Alpha')]);
    harness.detectChanges();

    expect(names()).toEqual(['Alpha']);
  });

  it('does not create a project with a name under 2 characters', async () => {
    await open([]);
    component.createForm.setValue({ name: 'A', description: '' });

    component.onSubmitCreate();

    http.expectNone(API);
  });

  it('adds the created project to the list and closes the form', async () => {
    await open([project(1, 'Alpha')]);
    component.toggleCreateForm();
    component.createForm.setValue({ name: 'Beta', description: 'Desc' });

    component.onSubmitCreate();
    const call = http.expectOne(API);
    expect(call.request.method).toBe('POST');
    expect(call.request.body).toEqual({ name: 'Beta', description: 'Desc' });
    call.flush(project(2, 'Beta'));
    harness.detectChanges();

    expect(names()).toEqual(['Alpha', 'Beta']);
    expect(component.showCreateForm).toBe(false);
  });

  it('removes a project when its delete button is clicked', async () => {
    await open([project(1, 'Alpha'), project(2, 'Beta')]);

    page().querySelector<HTMLButtonElement>('[aria-label="Supprimer"]')!.click();
    const call = http.expectOne(`${API}/1`);
    expect(call.request.method).toBe('DELETE');
    call.flush(null);
    harness.detectChanges();

    expect(names()).toEqual(['Beta']);
  });
});
