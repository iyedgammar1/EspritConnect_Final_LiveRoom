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
