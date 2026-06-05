export interface Evenement {
  idEvenement?: number;
  name: string;
  location?: string;
  linkUrl?: string;
  eventExternalId?: string;
  imageUrl?: string;
  startDate: string;
  endDate: string;
  description?: string;
  registrationOption?: string;
  maxParticipants?: number | null;
  inviteAudience?: boolean;
  approvalStatus?: 'PENDING' | 'APPROVED' | 'REJECTED' | string;
  creatorUserId?: number | null;
  creatorEmail?: string;
  creatorFullName?: string;
  creatorRole?: string;
  approvedByUserId?: number | null;
  submittedAt?: string;
  approvedAt?: string;
  inscriptions?: Inscription[];
}

export interface EventNotification {
  id?: number;
  recipientUserId?: number | null;
  recipientEmail?: string;
  title: string;
  message: string;
  type:
    | 'EVENT_SUBMITTED'
    | 'EVENT_APPROVED'
    | 'EVENT_REJECTED'
    | 'PARTICIPATION_REQUESTED'
    | 'PARTICIPATION_APPROVED'
    | 'PARTICIPATION_REJECTED'
    | 'EVENT_LIVE_STARTED'
    | string;
  eventId?: number | null;
  readNotification: boolean;
  createdAt: string;
}

export interface EventApprovalRequest {
  adminUserId?: number | null;
  adminEmail?: string;
  adminFullName?: string;
  reason?: string;
}

export interface Inscription {
  idInscription?: number;
  nomParticipant: string;
  prenomParticipant: string;
  emailParticipant: string;
  participantUserId?: number | null;
  participantFullName?: string;
  dateInscription?: string;
  status?: string;
  evenement?: Partial<Evenement>;
}

export interface InscriptionDTO {
  nomParticipant: string;
  prenomParticipant: string;
  emailParticipant: string;
  evenementId: number;
  participantUserId?: number | null;
  participantFullName?: string;
}

export interface EventLiveActor {
  userId?: number | null;
  email?: string;
  fullName?: string;
  role?: string;
}

export interface EventLiveStatus {
  sessionId?: number | null;
  eventId: number;
  status: 'SCHEDULED' | 'LIVE' | 'ENDED' | string;
  liveDay: boolean;
  canStart: boolean;
  canJoin: boolean;
  hostFullName?: string;
  startedAt?: string;
  endedAt?: string;
  message?: string;
}

export interface EventLiveMessage {
  id?: number;
  senderUserId?: number | null;
  senderEmail?: string;
  senderName?: string;
  senderRole?: string;
  type?: string;
  content: string;
  createdAt?: string;
}

export interface EventLiveQuestion {
  id?: number;
  askerUserId?: number | null;
  askerEmail?: string;
  askerName?: string;
  content: string;
  votes: number;
  answered?: boolean;
  createdAt?: string;
}

export interface EventLiveReaction {
  id?: number;
  messageId?: number | null;
  senderUserId?: number | null;
  senderEmail?: string;
  senderName?: string;
  reaction: string;
  createdAt?: string;
}
