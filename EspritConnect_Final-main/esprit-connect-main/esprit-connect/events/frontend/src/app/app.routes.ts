import { Routes } from '@angular/router';
import { EventBoardComponent } from './components/event-board/event-board.component';
import { PostEventComponent } from './components/post-event/post-event.component';
import { EventDetailComponent } from './components/event-detail/event-detail.component';
import { EventLiveRoomComponent } from './components/event-live-room/event-live-room.component';

export const routes: Routes = [
  { path: '', redirectTo: 'events', pathMatch: 'full' },
  { path: 'events', component: EventBoardComponent },
  { path: 'events/post', component: PostEventComponent },
  { path: 'events/edit/:id', component: PostEventComponent },
  { path: 'events/:id/live', component: EventLiveRoomComponent },
  { path: 'events/:id', component: EventDetailComponent },
  { path: '**', redirectTo: 'events' }
];
