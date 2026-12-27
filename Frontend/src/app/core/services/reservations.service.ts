import { HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import {
  ReservationDto,
  ReservationRequest,
  ResourceDto,
  ResourceRequest,
  ResourceType,
} from '../models/campus.models';
import { ApiService } from './api.service';

@Injectable({
  providedIn: 'root',
})
export class ReservationsService {
  private readonly api = inject(ApiService);

  // Ressources
  listResources(type?: ResourceType | '', active?: boolean | null): Observable<ResourceDto[]> {
    let params = new HttpParams();
    if (type) {
      params = params.set('type', type);
    }
    if (active !== null && active !== undefined) {
      params = params.set('active', String(active));
    }
    return this.api.get<ResourceDto[]>('/api/resources', params);
  }

  getResource(id: number): Observable<ResourceDto> {
    return this.api.get<ResourceDto>(`/api/resources/${id}`);
  }

  createResource(payload: ResourceRequest): Observable<ResourceDto> {
    return this.api.post<ResourceDto>('/api/resources', payload);
  }

  updateResource(id: number, payload: ResourceRequest): Observable<ResourceDto> {
    return this.api.put<ResourceDto>(`/api/resources/${id}`, payload);
  }

  activateResource(id: number): Observable<ResourceDto> {
    return this.api.patch<ResourceDto>(`/api/resources/${id}/activate`, {});
  }

  deactivateResource(id: number): Observable<ResourceDto> {
    return this.api.patch<ResourceDto>(`/api/resources/${id}/deactivate`, {});
  }

  deleteResource(id: number): Observable<void> {
    return this.api.delete<void>(`/api/resources/${id}`);
  }

  // Réservations
  listReservations(): Observable<ReservationDto[]> {
    return this.api.get<ReservationDto[]>('/api/reservations');
  }

  getReservation(id: number): Observable<ReservationDto> {
    return this.api.get<ReservationDto>(`/api/reservations/${id}`);
  }

  createReservation(payload: ReservationRequest): Observable<ReservationDto> {
    return this.api.post<ReservationDto>('/api/reservations', payload);
  }

  approveReservation(id: number): Observable<ReservationDto> {
    return this.api.post<ReservationDto>(`/api/reservations/${id}/approve`, {});
  }

  rejectReservation(id: number): Observable<ReservationDto> {
    return this.api.post<ReservationDto>(`/api/reservations/${id}/reject`, {});
  }

  cancelReservation(id: number): Observable<void> {
    return this.api.delete<void>(`/api/reservations/${id}`);
  }
}
