import { CommonModule } from '@angular/common';
import { Component, ElementRef, OnDestroy, OnInit, ViewChild } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterModule } from '@angular/router';
import {
  Evenement,
  EventLiveActor,
  EventLiveMessage,
  EventLiveReaction,
  EventLiveStatus
} from '../../models/evenement.model';
import { EvenementService } from '../../services/evenement.service';
import { ModuleNavigationService } from '../../services/module-navigation.service';

interface LiveParticipant {
  clientId: string;
  userId?: number | null;
  email?: string;
  name: string;
  role: string;
  host: boolean;
}

interface LiveSocketMessage {
  type: string;
  clientId?: string;
  senderId?: string;
  senderName?: string;
  targetId?: string;
  host?: boolean;
  message?: string;
  participants?: LiveParticipant[];
  item?: EventLiveMessage | EventLiveReaction;
  payload?: any;
}

@Component({
  selector: 'app-event-live-room',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterModule],
  templateUrl: './event-live-room.component.html',
  styleUrls: ['./event-live-room.component.css']
})
export class EventLiveRoomComponent implements OnInit, OnDestroy {
  @ViewChild('localVideo') localVideo?: ElementRef<HTMLVideoElement>;
  @ViewChild('remoteVideo') remoteVideo?: ElementRef<HTMLVideoElement>;
  @ViewChild('messageList') messageList?: ElementRef<HTMLDivElement>;

  evenement: Evenement | null = null;
  status?: EventLiveStatus;
  messages: EventLiveMessage[] = [];
  participants: LiveParticipant[] = [];
  floatingReactions: EventLiveReaction[] = [];
  messageReactions: Record<number, Record<string, number>> = {};
  chatMessage = '';
  liveError = '';
  liveInfo = '';
  loading = true;
  joined = false;
  connecting = false;
  canHost = false;
  isHostSession = false;
  audioEnabled = true;
  videoEnabled = true;
  screenSharing = false;
  localStream?: MediaStream;
  remoteStream?: MediaStream;

  readonly messageReactionOptions = [
    { value: 'LOVE', label: 'Love', icon: 'bi-heart-fill' },
    { value: 'HAHA', label: 'Haha', icon: 'bi-emoji-laughing' },
    { value: 'GRR', label: 'Grr', icon: 'bi-emoji-angry' }
  ];

  private readonly clientId = `live-${Math.random().toString(36).slice(2)}-${Date.now()}`;
  private eventId: number | null = null;
  private ws?: WebSocket;
  private cameraStream?: MediaStream;
  private screenStream?: MediaStream;
  private peerConnections = new Map<string, RTCPeerConnection>();

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private evenementService: EvenementService,
    public nav: ModuleNavigationService
  ) {}

  ngOnInit(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    if (!Number.isFinite(id) || id <= 0) {
      this.liveError = 'Evenement introuvable.';
      this.loading = false;
      return;
    }

    this.eventId = id;
    this.loadEvent(id);
  }

  ngOnDestroy(): void {
    this.cleanupSession();
  }

  get actor(): EventLiveActor {
    return {
      userId: this.nav.userId(),
      email: this.nav.email(),
      fullName: this.nav.fullName(),
      role: this.nav.role()
    };
  }

  get isLive(): boolean {
    return this.status?.status === 'LIVE';
  }

  get canStartLive(): boolean {
    return !!this.status?.canStart && this.canHost && !this.joined;
  }

  get canJoinLive(): boolean {
    return this.isLive && !!this.status?.canJoin && !this.joined;
  }

  get hostName(): string {
    return this.status?.hostFullName || this.participants.find(participant => participant.host)?.name || 'organisateur';
  }

  get viewerCount(): number {
    return this.participants.length;
  }

  startLive(): void {
    if (!this.eventId || this.connecting) return;
    this.connecting = true;
    this.liveError = '';
    this.liveInfo = '';

    this.evenementService.startLive(this.eventId, this.actor).subscribe({
      next: (status) => {
        this.status = status;
        this.connecting = false;
        this.joinLive(true);
      },
      error: (err) => {
        this.connecting = false;
        this.liveError = this.apiError(err, 'Impossible de lancer le live.');
      }
    });
  }

  joinLive(asHost = false): void {
    if (!this.eventId || this.connecting || this.joined) return;

    this.liveError = '';
    this.liveInfo = '';
    this.connecting = true;
    this.isHostSession = asHost && this.canHost;
    this.loadLiveHistory();
    this.openSocket();
  }

  leaveLive(): void {
    this.cleanupSession();
    this.loadLiveStatus(false);
  }

  endLive(): void {
    if (!this.eventId || !this.isHostSession) return;

    this.evenementService.endLive(this.eventId, this.actor).subscribe({
      next: (status) => {
        this.status = status;
        this.send({ type: 'live-ended' });
        this.cleanupSession();
        this.liveInfo = 'Live termine.';
      },
      error: (err) => this.liveError = this.apiError(err, 'Impossible de terminer le live.')
    });
  }

  sendChat(): void {
    const content = this.chatMessage.trim();
    if (!content) return;
    this.send({ type: 'chat', content });
    this.chatMessage = '';
  }

  sendLove(): void {
    this.send({ type: 'reaction', reaction: 'LOVE' });
  }

  reactToMessage(message: EventLiveMessage, reaction: string): void {
    if (!message.id) return;
    this.send({ type: 'reaction', reaction, messageId: message.id });
  }

  async toggleAudio(): Promise<void> {
    if (!this.isHostSession) return;
    await this.prepareLocalStream();
    this.audioEnabled = !this.audioEnabled;
    this.localStream?.getAudioTracks().forEach(track => track.enabled = this.audioEnabled);
    this.cameraStream?.getAudioTracks().forEach(track => track.enabled = this.audioEnabled);
  }

  async toggleVideo(): Promise<void> {
    if (!this.isHostSession) return;
    await this.prepareLocalStream();
    this.videoEnabled = !this.videoEnabled;
    this.localStream?.getVideoTracks().forEach(track => track.enabled = this.videoEnabled);
    this.cameraStream?.getVideoTracks().forEach(track => track.enabled = this.videoEnabled);
  }

  async toggleScreenShare(): Promise<void> {
    if (!this.isHostSession) return;
    if (this.screenSharing) {
      this.stopScreenShare();
      return;
    }

    try {
      await this.prepareLocalStream();
      this.screenStream = await navigator.mediaDevices.getDisplayMedia({ video: true, audio: false });
      const screenTrack = this.screenStream.getVideoTracks()[0];
      if (!screenTrack) return;

      screenTrack.enabled = this.videoEnabled;
      screenTrack.onended = () => this.stopScreenShare();
      await this.replaceOutgoingVideoTrack(screenTrack);
      const audioTracks = this.cameraStream?.getAudioTracks() || [];
      this.localStream = new MediaStream([screenTrack, ...audioTracks]);
      this.screenSharing = true;
      this.attachLocalStream();
    } catch {
      this.liveError = 'Partage d ecran indisponible.';
    }
  }

  reactionCount(message: EventLiveMessage, value: string): number {
    if (!message.id) return 0;
    return this.messageReactions[message.id]?.[value] || 0;
  }

  reactionLabel(value: string): string {
    return this.messageReactionOptions.find(option => option.value === value)?.label || value;
  }

  formatTime(value?: string): string {
    if (!value) return '';
    return new Date(value).toLocaleTimeString('fr-FR', { hour: '2-digit', minute: '2-digit' });
  }

  backToEvent(): void {
    if (this.eventId) {
      this.router.navigate(['/events', this.eventId]);
    } else {
      this.router.navigate(['/events']);
    }
  }

  private loadEvent(id: number): void {
    this.evenementService.getEvenementById(id).subscribe({
      next: (event) => {
        this.evenement = event;
        this.canHost = this.nav.isAdmin() || this.isCreator(event);
        this.loading = false;
        this.loadLiveStatus(true);
      },
      error: () => {
        this.liveError = 'Evenement introuvable.';
        this.loading = false;
      }
    });
  }

  private loadLiveStatus(autoJoin: boolean): void {
    if (!this.eventId) return;
    this.evenementService.getLiveStatus(this.eventId, this.actor).subscribe({
      next: (status) => {
        this.status = status;
        if (autoJoin && status.status === 'LIVE') {
          this.joinLive(this.canHost);
        }
      },
      error: (err) => this.liveError = this.apiError(err, 'Impossible de charger le statut live.')
    });
  }

  private loadLiveHistory(): void {
    if (!this.eventId) return;
    this.evenementService.getLiveMessages(this.eventId).subscribe({
      next: (messages) => {
        this.messages = messages;
        this.scrollChat();
      },
      error: () => this.messages = []
    });
  }

  private openSocket(): void {
    if (!this.eventId) return;

    this.ws?.close();
    const params = new URLSearchParams({
      eventId: String(this.eventId),
      clientId: this.clientId,
      host: String(this.isHostSession),
      role: this.actor.role || 'STUDENT',
      fullName: this.actor.fullName || 'Utilisateur',
      email: this.actor.email || ''
    });
    if (this.actor.userId !== null && this.actor.userId !== undefined) {
      params.set('userId', String(this.actor.userId));
    }

    const protocol = window.location.protocol === 'https:' ? 'wss' : 'ws';
    const backendHost = window.location.hostname || 'localhost';
    this.ws = new WebSocket(`${protocol}://${backendHost}:8088/GestionEvenement/ws/events/live?${params.toString()}`);

    this.ws.onopen = async () => {
      this.joined = true;
      this.connecting = false;
      if (this.isHostSession) {
        await this.prepareLocalStream();
        this.send({ type: 'host-ready' });
      } else {
        this.send({ type: 'viewer-ready' });
      }
    };
    this.ws.onmessage = (event) => this.handleSocketMessage(event);
    this.ws.onerror = () => {
      this.connecting = false;
      this.liveError = 'Connexion live indisponible.';
    };
    this.ws.onclose = () => {
      this.connecting = false;
      this.joined = false;
    };
  }

  private async handleSocketMessage(event: MessageEvent): Promise<void> {
    const message = JSON.parse(event.data) as LiveSocketMessage;

    switch (message.type) {
      case 'presence':
        this.participants = message.participants || [];
        break;
      case 'chat':
        this.messages = [...this.messages, message.item as EventLiveMessage].filter(Boolean).slice(-100);
        this.scrollChat();
        break;
      case 'reaction':
        this.handleReaction(message.item as EventLiveReaction);
        break;
      case 'viewer-ready':
        if (this.isHostSession && message.senderId) {
          await this.createOfferForViewer(message.senderId);
        }
        break;
      case 'host-ready':
        if (!this.isHostSession && message.senderId) {
          this.send({ type: 'viewer-ready', targetId: message.senderId });
        }
        break;
      case 'offer':
        await this.handleOffer(message);
        break;
      case 'answer':
        await this.handleAnswer(message);
        break;
      case 'ice':
        await this.handleIce(message);
        break;
      case 'live-ended':
        this.liveInfo = 'Live termine par l organisateur.';
        this.cleanupSession();
        this.loadLiveStatus(false);
        break;
      case 'error':
        this.liveError = message.message || 'Erreur live.';
        break;
    }
  }

  private handleReaction(reaction: EventLiveReaction): void {
    if (!reaction) return;
    if (reaction.messageId) {
      const current = this.messageReactions[reaction.messageId] || {};
      this.messageReactions = {
        ...this.messageReactions,
        [reaction.messageId]: {
          ...current,
          [reaction.reaction]: (current[reaction.reaction] || 0) + 1
        }
      };
      return;
    }

    this.floatingReactions = [reaction, ...this.floatingReactions].slice(0, 8);
  }

  private async prepareLocalStream(): Promise<void> {
    if (this.cameraStream) {
      this.localStream = this.localStream || this.cameraStream;
      this.attachLocalStream();
      return;
    }

    try {
      this.cameraStream = await navigator.mediaDevices.getUserMedia({ video: true, audio: true });
      this.cameraStream.getAudioTracks().forEach(track => track.enabled = this.audioEnabled);
      this.cameraStream.getVideoTracks().forEach(track => track.enabled = this.videoEnabled);
      this.localStream = this.cameraStream;
      this.attachLocalStream();
    } catch {
      this.liveError = 'Camera ou micro indisponible. Le chat reste accessible.';
    }
  }

  private async createOfferForViewer(viewerId: string): Promise<void> {
    if (!this.isHostSession || viewerId === this.clientId) return;

    await this.prepareLocalStream();
    const pc = this.createPeerConnection(viewerId);
    const stream = this.localStream;
    if (stream) {
      stream.getTracks().forEach(track => {
        if (!pc.getSenders().some(sender => sender.track === track)) {
          pc.addTrack(track, stream);
        }
      });
    }

    const offer = await pc.createOffer();
    await pc.setLocalDescription(offer);
    this.send({
      type: 'offer',
      targetId: viewerId,
      payload: { description: pc.localDescription }
    });
  }

  private async handleOffer(message: LiveSocketMessage): Promise<void> {
    if (this.isHostSession || !message.senderId) return;
    const description = message.payload?.description as RTCSessionDescriptionInit | undefined;
    if (!description) return;

    const pc = this.createPeerConnection(message.senderId);
    await pc.setRemoteDescription(new RTCSessionDescription(description));
    const answer = await pc.createAnswer();
    await pc.setLocalDescription(answer);
    this.send({
      type: 'answer',
      targetId: message.senderId,
      payload: { description: pc.localDescription }
    });
  }

  private async handleAnswer(message: LiveSocketMessage): Promise<void> {
    if (!this.isHostSession || !message.senderId) return;
    const description = message.payload?.description as RTCSessionDescriptionInit | undefined;
    const pc = this.peerConnections.get(message.senderId);
    if (!description || !pc) return;
    await pc.setRemoteDescription(new RTCSessionDescription(description));
  }

  private async handleIce(message: LiveSocketMessage): Promise<void> {
    if (!message.senderId) return;
    const candidate = message.payload?.candidate as RTCIceCandidateInit | undefined;
    const pc = this.peerConnections.get(message.senderId) || this.createPeerConnection(message.senderId);
    if (candidate) {
      await pc.addIceCandidate(new RTCIceCandidate(candidate));
    }
  }

  private createPeerConnection(peerId: string): RTCPeerConnection {
    const existing = this.peerConnections.get(peerId);
    if (existing) return existing;

    const pc = new RTCPeerConnection({
      iceServers: [{ urls: 'stun:stun.l.google.com:19302' }]
    });

    pc.onicecandidate = (event) => {
      if (event.candidate) {
        this.send({
          type: 'ice',
          targetId: peerId,
          payload: { candidate: event.candidate }
        });
      }
    };

    pc.ontrack = (event) => {
      this.remoteStream = event.streams?.[0] || this.remoteStream || new MediaStream();
      if (!event.streams?.[0]) {
        this.remoteStream.addTrack(event.track);
      }
      this.attachRemoteStream();
    };

    pc.onconnectionstatechange = () => {
      if (['failed', 'disconnected', 'closed'].includes(pc.connectionState)) {
        this.peerConnections.delete(peerId);
      }
    };

    this.peerConnections.set(peerId, pc);
    return pc;
  }

  private async replaceOutgoingVideoTrack(track: MediaStreamTrack): Promise<void> {
    const replacements = Array.from(this.peerConnections.values())
      .flatMap(pc => pc.getSenders())
      .filter(sender => sender.track?.kind === 'video')
      .map(sender => sender.replaceTrack(track));
    await Promise.all(replacements);
  }

  private async stopScreenShare(): Promise<void> {
    if (!this.screenSharing) return;
    this.screenStream?.getTracks().forEach(track => track.stop());
    this.screenStream = undefined;
    this.screenSharing = false;

    const cameraVideo = this.cameraStream?.getVideoTracks()[0];
    if (cameraVideo) {
      cameraVideo.enabled = this.videoEnabled;
      await this.replaceOutgoingVideoTrack(cameraVideo);
    }
    this.localStream = this.cameraStream;
    this.attachLocalStream();
  }

  private attachLocalStream(): void {
    window.setTimeout(() => {
      if (this.localVideo?.nativeElement && this.localStream) {
        this.localVideo.nativeElement.srcObject = this.localStream;
      }
    });
  }

  private attachRemoteStream(): void {
    window.setTimeout(() => {
      if (this.remoteVideo?.nativeElement && this.remoteStream) {
        this.remoteVideo.nativeElement.srcObject = this.remoteStream;
        this.remoteVideo.nativeElement.play().catch(() => undefined);
      }
    });
  }

  private scrollChat(): void {
    window.setTimeout(() => {
      const el = this.messageList?.nativeElement;
      if (el) {
        el.scrollTop = el.scrollHeight;
      }
    });
  }

  private send(payload: Record<string, unknown>): void {
    if (this.ws?.readyState === WebSocket.OPEN) {
      this.ws.send(JSON.stringify(payload));
    }
  }

  private cleanupSession(): void {
    this.ws?.close();
    this.ws = undefined;
    this.screenStream?.getTracks().forEach(track => track.stop());
    this.screenStream = undefined;
    this.cameraStream?.getTracks().forEach(track => track.stop());
    this.cameraStream = undefined;
    this.localStream = undefined;
    this.remoteStream = undefined;
    this.peerConnections.forEach(pc => pc.close());
    this.peerConnections.clear();
    this.participants = [];
    this.joined = false;
    this.connecting = false;
    this.isHostSession = false;
    this.screenSharing = false;
  }

  private isCreator(event: Evenement): boolean {
    const userId = this.nav.userId();
    const email = this.nav.email();
    return (userId !== null && event.creatorUserId === userId)
      || (!!email && !!event.creatorEmail && email.toLowerCase() === event.creatorEmail.toLowerCase());
  }

  private apiError(err: any, fallback: string): string {
    return err?.error?.message || err?.error || err?.message || fallback;
  }
}
