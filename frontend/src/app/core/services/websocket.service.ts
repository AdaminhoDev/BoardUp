import { inject, Injectable } from '@angular/core';
import { RxStomp } from '@stomp/rx-stomp';
import SockJS from 'sockjs-client';
import { map, Observable } from 'rxjs';
import { BoardEvent } from '../models/project.models';
import { AuthService } from './auth.service';

@Injectable({ providedIn: 'root' })
export class WebSocketService {

  private authService = inject(AuthService);
  private rxStomp = new RxStomp();

  connect() {
    if (this.rxStomp.active) return;

    const token = this.authService.getToken();

    this.rxStomp.configure({
      webSocketFactory: () => new SockJS('http://localhost:8080/ws'),
      reconnectDelay: 5000,
      connectHeaders: {
        Authorization: `Bearer ${token}`,
      },
    });

    this.rxStomp.activate();
  }

  watchBoard(boardId: number): Observable<BoardEvent> {
    return this.rxStomp.watch(`/topic/boards/${boardId}`).pipe(
      map(message => JSON.parse(message.body) as BoardEvent)
    );
  }

  disconnect() {
    this.rxStomp.deactivate();
  }
}
