import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { BehaviorSubject } from 'rxjs';
import { tap } from 'rxjs/operators';
import { BoardRequest, BoardResponse, ProjectRequest, ProjectResponse } from '../models/project.models';

// BehaviorSubject : un Observable qui mémorise sa dernière valeur.
// Contrairement à un Observable classique, un nouvel abonné reçoit immédiatement
// la valeur courante sans attendre le prochain événement.

@Injectable({ providedIn: 'root' })
export class ProjectService {

  private readonly API_URL = 'http://localhost:8080/api/projects';

  private projectsSubject = new BehaviorSubject<ProjectResponse[]>([]);
  projects$ = this.projectsSubject.asObservable(); // exposé en lecture seule

  constructor(private http: HttpClient) {}

  getProject(id: number) {
    return this.http.get<ProjectResponse>(`${this.API_URL}/${id}`);
  }

  loadProjects() {
    return this.http.get<ProjectResponse[]>(this.API_URL).pipe(
      tap(projects => this.projectsSubject.next(projects))
    );
  }

  createProject(data: ProjectRequest) {
    return this.http.post<ProjectResponse>(this.API_URL, data).pipe(
      tap(project => this.projectsSubject.next([...this.projectsSubject.value, project]))
    );
  }

  deleteProject(id: number) {
    return this.http.delete(`${this.API_URL}/${id}`).pipe(
      tap(() => this.projectsSubject.next(
        this.projectsSubject.value.filter(p => p.id !== id)
      ))
    );
  }

  // --- Boards ---

  getBoard(boardId: number) {
    return this.http.get<BoardResponse>(`http://localhost:8080/api/boards/${boardId}`);
  }

  getBoards(projectId: number) {
    return this.http.get<BoardResponse[]>(`${this.API_URL}/${projectId}/boards`);
  }

  createBoard(projectId: number, data: BoardRequest) {
    return this.http.post<BoardResponse>(`${this.API_URL}/${projectId}/boards`, data);
  }

  deleteBoard(projectId: number, boardId: number) {
    return this.http.delete(`${this.API_URL}/${projectId}/boards/${boardId}`);
  }
}
