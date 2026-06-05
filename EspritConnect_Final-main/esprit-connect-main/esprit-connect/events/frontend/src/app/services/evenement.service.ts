import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  EventApprovalRequest,
  EventLiveActor,
  EventLiveMessage,
  EventLiveQuestion,
  EventLiveStatus,
  EventNotification,
  Evenement,
  Inscription,
  InscriptionDTO
} from '../models/evenement.model';

export interface AiEventRequest {
  name?: string;
  location?: string;
  startDate?: string;
  endDate?: string;
  description?: string;
  registrationOption?: string;
  maxParticipants?: number | null;
}

export interface AiTextResponse {
  content: string;
  tags?: string[];
}

export interface AiImageRequest extends AiEventRequest {
  sourceImage?: string;
  styleHint?: string;
  posterMode?: boolean;
  imageVariation?: number;
}

export interface AiImageResponse {
  imageDataUrl: string;
  provider?: string;
  prompt?: string;
}

@Injectable({ providedIn: 'root' })
export class EvenementService {
  private baseUrl = 'http://localhost:8088/GestionEvenement/api';

  constructor(private http: HttpClient) {}

  // ---- Événements ----
  getAllEvenements(): Observable<Evenement[]> {
    return this.http.get<Evenement[]>(`${this.baseUrl}/evenements/retrieve-all`);
  }

  getUpcomingEvenements(): Observable<Evenement[]> {
    return this.http.get<Evenement[]>(`${this.baseUrl}/evenements/upcoming`);
  }

  getEvenementById(id: number): Observable<Evenement> {
    return this.http.get<Evenement>(`${this.baseUrl}/evenements/retrieve/${id}`);
  }

  getEvenementByIdForAdmin(id: number): Observable<Evenement> {
    return this.http.get<Evenement>(`${this.baseUrl}/evenements/admin/retrieve/${id}`);
  }

  getPendingEvenements(): Observable<Evenement[]> {
    return this.http.get<Evenement[]>(`${this.baseUrl}/evenements/pending`);
  }

  getMyPendingEvenements(userId: number | null, email: string): Observable<Evenement[]> {
    return this.http.get<Evenement[]>(`${this.baseUrl}/evenements/pending/mine`, {
      params: this.recipientParams(userId, email)
    });
  }

  addEvenement(dto: Evenement): Observable<Evenement> {
    return this.http.post<Evenement>(`${this.baseUrl}/evenements/add`, dto);
  }

  updateEvenement(id: number, dto: Evenement): Observable<Evenement> {
    return this.http.put<Evenement>(`${this.baseUrl}/evenements/update/${id}`, dto);
  }

  deleteEvenement(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/evenements/delete/${id}`);
  }

  approveEvenement(id: number, request: EventApprovalRequest): Observable<Evenement> {
    return this.http.post<Evenement>(`${this.baseUrl}/evenements/${id}/approve`, request);
  }

  rejectEvenement(id: number, request: EventApprovalRequest): Observable<Evenement> {
    return this.http.post<Evenement>(`${this.baseUrl}/evenements/${id}/reject`, request);
  }

  getEventNotifications(userId: number | null, email: string): Observable<EventNotification[]> {
    return this.http.get<EventNotification[]>(`${this.baseUrl}/event-notifications`, {
      params: this.recipientParams(userId, email)
    });
  }

  getUnreadEventNotificationCount(userId: number | null, email: string): Observable<{ count: number }> {
    return this.http.get<{ count: number }>(`${this.baseUrl}/event-notifications/unread-count`, {
      params: this.recipientParams(userId, email)
    });
  }

  markEventNotificationsRead(userId: number | null, email: string): Observable<void> {
    return this.http.post<void>(`${this.baseUrl}/event-notifications/mark-read`, null, {
      params: this.recipientParams(userId, email)
    });
  }

  markEventNotificationRead(notificationId: number): Observable<void> {
    return this.http.post<void>(`${this.baseUrl}/event-notifications/${notificationId}/mark-read`, null);
  }

  deleteEventNotification(notificationId: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/event-notifications/${notificationId}`);
  }

  deleteEventNotifications(userId: number | null, email: string): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/event-notifications`, {
      params: this.recipientParams(userId, email)
    });
  }

  // ---- Event Live Room ----
  getLiveStatus(eventId: number, actor: EventLiveActor): Observable<EventLiveStatus> {
    return this.http.get<EventLiveStatus>(`${this.baseUrl}/evenements/${eventId}/live/status`, {
      params: this.liveActorParams(actor)
    });
  }

  startLive(eventId: number, actor: EventLiveActor): Observable<EventLiveStatus> {
    return this.http.post<EventLiveStatus>(`${this.baseUrl}/evenements/${eventId}/live/start`, actor);
  }

  endLive(eventId: number, actor: EventLiveActor): Observable<EventLiveStatus> {
    return this.http.post<EventLiveStatus>(`${this.baseUrl}/evenements/${eventId}/live/end`, actor);
  }

  getLiveMessages(eventId: number): Observable<EventLiveMessage[]> {
    return this.http.get<EventLiveMessage[]>(`${this.baseUrl}/evenements/${eventId}/live/messages`);
  }

  getLiveQuestions(eventId: number): Observable<EventLiveQuestion[]> {
    return this.http.get<EventLiveQuestion[]>(`${this.baseUrl}/evenements/${eventId}/live/questions`);
  }

  // ---- AI Event Assistant ----
  generateDescriptionWithAi(dto: AiEventRequest): Observable<AiTextResponse> {
    return this.http.post<AiTextResponse>(`${this.baseUrl}/ai/events/generate-description`, dto);
  }

  improveDescriptionWithAi(dto: AiEventRequest): Observable<AiTextResponse> {
    return this.http.post<AiTextResponse>(`${this.baseUrl}/ai/events/improve-description`, dto);
  }

  generateTagsWithAi(dto: AiEventRequest): Observable<AiTextResponse> {
    return this.http.post<AiTextResponse>(`${this.baseUrl}/ai/events/generate-tags`, dto);
  }

  generateImageWithAi(dto: AiImageRequest): Observable<AiImageResponse> {
    return this.http.post<AiImageResponse>(`${this.baseUrl}/ai/events/generate-image`, dto);
  }

  // ---- Inscriptions ----
  inscrire(dto: InscriptionDTO): Observable<Inscription> {
    return this.http.post<Inscription>(`${this.baseUrl}/inscriptions/inscrire`, dto);
  }

  getInscriptionsByEvenement(evenementId: number): Observable<Inscription[]> {
    return this.http.get<Inscription[]>(`${this.baseUrl}/inscriptions/by-evenement/${evenementId}`);
  }

  annulerInscription(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/inscriptions/annuler/${id}`);
  }

  confirmerInscription(id: number): Observable<Inscription> {
    return this.http.post<Inscription>(`${this.baseUrl}/inscriptions/${id}/confirmer`, null);
  }

  refuserInscription(id: number): Observable<Inscription> {
    return this.http.post<Inscription>(`${this.baseUrl}/inscriptions/${id}/refuser`, null);
  }

  private recipientParams(userId: number | null, email: string): HttpParams {
    let params = new HttpParams();
    if (userId !== null) {
      params = params.set('userId', userId);
    }
    if (email.trim()) {
      params = params.set('email', email.trim());
    }
    return params;
  }

  private liveActorParams(actor: EventLiveActor): HttpParams {
    let params = new HttpParams();
    if (actor.userId !== null && actor.userId !== undefined) {
      params = params.set('userId', actor.userId);
    }
    if (actor.email?.trim()) {
      params = params.set('email', actor.email.trim());
    }
    if (actor.fullName?.trim()) {
      params = params.set('fullName', actor.fullName.trim());
    }
    if (actor.role?.trim()) {
      params = params.set('role', actor.role.trim());
    }
    return params;
  }
}
