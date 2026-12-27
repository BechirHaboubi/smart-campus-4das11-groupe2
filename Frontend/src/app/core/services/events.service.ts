import { HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import {
  ClubDto,
  ClubPayload,
  EventDto,
  EventPayload,
  EventResponseDto,
  MembershipDto,
  MembershipRole,
  MembershipStatus,
  RegistrationDto,
  RegistrationStatus,
} from '../models/campus.models';
import { ApiService } from './api.service';

@Injectable({
  providedIn: 'root',
})
export class EventsService {
  private readonly api = inject(ApiService);

  // Événements
  listEvents(): Observable<EventDto[]> {
    return this.api.get<EventDto[]>('/api/events');
  }

  getEventDetails(id: number): Observable<EventResponseDto> {
    return this.api.get<EventResponseDto>(`/api/events/${id}`);
  }

  createEvent(payload: EventPayload, clubId?: number | null): Observable<EventDto> {
    const params = clubId ? new HttpParams().set('clubId', String(clubId)) : undefined;
    return this.api.post<EventDto>(`/api/events${params ? '?' + params.toString() : ''}`, payload);
  }

  updateEvent(id: number, payload: EventPayload, clubId?: number | null): Observable<EventDto> {
    const params = clubId ? new HttpParams().set('clubId', String(clubId)) : undefined;
    return this.api.put<EventDto>(`/api/events/${id}${params ? '?' + params.toString() : ''}`, payload);
  }

  deleteEvent(id: number): Observable<void> {
    return this.api.delete<void>(`/api/events/${id}`);
  }

  // Clubs
  listClubs(): Observable<ClubDto[]> {
    return this.api.get<ClubDto[]>('/api/clubs');
  }

  createClub(payload: ClubPayload): Observable<ClubDto> {
    return this.api.post<ClubDto>('/api/clubs', payload);
  }

  updateClub(id: number, payload: ClubPayload): Observable<ClubDto> {
    return this.api.put<ClubDto>(`/api/clubs/${id}`, payload);
  }

  deleteClub(id: number): Observable<void> {
    return this.api.delete<void>(`/api/clubs/${id}`);
  }

  // Adhésions
  listMemberships(): Observable<MembershipDto[]> {
    return this.api.get<MembershipDto[]>('/api/memberships');
  }

  listMembershipsByUser(userId: string): Observable<MembershipDto[]> {
    return this.api.get<MembershipDto[]>(`/api/memberships/user/${encodeURIComponent(userId)}`);
  }

  createMembership(
    clubId: number,
    payload: { userId: string; role: MembershipRole; status: MembershipStatus },
  ): Observable<MembershipDto> {
    return this.api.post<MembershipDto>(`/api/memberships?clubId=${clubId}`, payload);
  }

  deleteMembership(id: number): Observable<void> {
    return this.api.delete<void>(`/api/memberships/${id}`);
  }

  // Inscriptions
  listRegistrations(): Observable<RegistrationDto[]> {
    return this.api.get<RegistrationDto[]>('/api/registrations');
  }

  listRegistrationsByUser(userId: string): Observable<RegistrationDto[]> {
    return this.api.get<RegistrationDto[]>(`/api/registrations/user/${encodeURIComponent(userId)}`);
  }

  createRegistration(
    eventId: number,
    payload: { userId: string; status: RegistrationStatus },
  ): Observable<RegistrationDto> {
    return this.api.post<RegistrationDto>(`/api/registrations?eventId=${eventId}`, payload);
  }

  deleteRegistration(id: number): Observable<void> {
    return this.api.delete<void>(`/api/registrations/${id}`);
  }
}
