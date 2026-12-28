// ===== Réservations & Ressources (ms-reservations) =====
export type ResourceType = 'ROOM' | 'EQUIPMENT';
export type SourceType = 'MANUAL' | 'EVENT';
export type ReservationStatus = 'PENDING' | 'APPROVED' | 'REJECTED' | 'CANCELLED';

export interface ResourceDto {
  id: number;
  name: string;
  type: ResourceType;
  capacity: number | null;
  totalQuantity: number | null;
  active: boolean;
}

export interface ResourceRequest {
  name: string;
  type: ResourceType;
  capacity: number | null;
  totalQuantity: number | null;
}

export interface ReservationDto {
  id: number;
  requesterId: string;
  resourceId: number;
  resourceName: string;
  resourceType: ResourceType;
  quantity: number;
  participantCount: number | null;
  startDateTime: string;
  endDateTime: string;
  status: ReservationStatus;
  sourceType: SourceType;
  sourceReference: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface ReservationRequest {
  requesterId: string;
  resourceId: number;
  quantity: number;
  participantCount: number | null;
  startDateTime: string;
  endDateTime: string;
  sourceType: SourceType;
  sourceReference: string | null;
}

// ===== Événements, Clubs, Adhésions, Inscriptions (ms-evenements) =====
export type OrganizerType = 'CLUB' | 'INSTITUTION';
export type EventStatus = 'DRAFT' | 'PENDING' | 'PUBLISHED' | 'CANCELLED' | 'COMPLETED';
export type ClubStatus = 'ACTIVE' | 'INACTIVE' | 'SUSPENDED';
export type MembershipRole = 'MEMBER' | 'MANAGER';
export type MembershipStatus = 'PENDING' | 'APPROVED' | 'REJECTED';
export type RegistrationStatus = 'CONFIRMED' | 'WAITLISTED' | 'CANCELLED';

export interface RegistrationDto {
  id: number;
  eventId?: number | null;
  userId: string;
  status: RegistrationStatus;
  waitlistRank: number | null;
  registeredAt: string | null;
}

export interface EventDto {
  id: number;
  organizerType: OrganizerType;
  clubId?: number | null;
  organizerId: string;
  title: string;
  description: string;
  dates: string | null;
  capacity: number | null;
  roomId: number | null;
  reservationId: number | null;
  resourceId: number | null;
  status: EventStatus;
  registrations?: RegistrationDto[];
}

export interface EventResponseDto extends EventDto {
  resource: ResourceDto | null;
}

export interface EventPayload {
  organizerType: OrganizerType;
  organizerId: string;
  title: string;
  description: string;
  dates: string | null;
  capacity: number | null;
  roomId: number | null;
  reservationId: number | null;
  resourceId: number | null;
  status: EventStatus;
}

export interface MembershipDto {
  id: number;
  clubId?: number | null;
  userId: string;
  role: MembershipRole;
  status: MembershipStatus;
  requestedAt: string | null;
  decidedAt: string | null;
}

export interface ClubDto {
  id: number;
  name: string;
  description: string;
  category: string;
  status: ClubStatus;
  memberships?: MembershipDto[];
  events?: EventDto[];
}

export interface ClubPayload {
  name: string;
  description: string;
  category: string;
  status: ClubStatus;
}

// ===== Annonces (ms-annonces) =====
export interface AnnonceDto {
  id: number;
  title: string;
  description: string;
  eventId: number | null;
}

export interface AnnonceResponseDto extends AnnonceDto {
  event: {
    id: number;
    title: string;
    description?: string;
    status?: string;
    dates?: string | null;
    capacity?: number | null;
    resourceId?: number | null;
  } | null;
}

export interface AnnoncePayload {
  title: string;
  description: string;
  eventId: number | null;
}

// ===== Objets perdus (ms-objets-perdus) =====
export type ItemType = 'LOST' | 'FOUND';
export type ItemStatus = 'OPEN' | 'MATCH_PROPOSED' | 'CLAIM_PENDING' | 'RETURNED' | 'EXPIRED';
export type ClaimStatus = 'PENDING' | 'APPROVED' | 'REJECTED';

export interface MatchDto {
  otherItemId: string;
  score: number;
}

export interface HandoverDto {
  point: string;
  handedAt: string | null;
  handedBy: string;
}

export interface ItemDto {
  id?: string;
  type: ItemType;
  title: string;
  description: string;
  category: string;
  placeText: string;
  roomId: number | null;
  eventDate: string | null;
  photoRef: string | null;
  attributes?: Record<string, string> | null;
  reporterId: string;
  verificationQuestion: string;
  status?: ItemStatus;
  expiresAt?: string | null;
  matches?: MatchDto[];
  handover?: HandoverDto | null;
}

export interface ClaimDto {
  claimId?: string;
  itemId: string;
  claimantId: string;
  answer: string;
  status?: ClaimStatus;
  decidedBy?: string | null;
  decidedAt?: string | null;
}

// ===== Notifications (ms-notifications) =====
export interface NotificationDto {
  id: number;
  message_id: string | null;
  event_type: string;
  entity_id: string | null;
  recipient_id: string | null;
  title: string;
  message: string;
  payload_json?: string | null;
  is_read: boolean;
  created_at: string;
}
