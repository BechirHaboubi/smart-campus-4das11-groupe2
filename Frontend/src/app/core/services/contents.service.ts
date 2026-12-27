import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { AnnonceDto, AnnoncePayload, AnnonceResponseDto } from '../models/campus.models';
import { ApiService } from './api.service';

@Injectable({
  providedIn: 'root',
})
export class ContentsService {
  private readonly api = inject(ApiService);

  listContents(): Observable<AnnonceDto[]> {
    return this.api.get<AnnonceDto[]>('/api/contents');
  }

  getContent(id: number): Observable<AnnonceDto> {
    return this.api.get<AnnonceDto>(`/api/contents/${id}`);
  }

  getContentDetails(id: number): Observable<AnnonceResponseDto> {
    return this.api.get<AnnonceResponseDto>(`/api/contents/${id}/details`);
  }

  createContent(payload: AnnoncePayload): Observable<AnnonceDto> {
    return this.api.post<AnnonceDto>('/api/contents', payload);
  }

  updateContent(id: number, payload: AnnoncePayload): Observable<AnnonceDto> {
    return this.api.put<AnnonceDto>(`/api/contents/${id}`, payload);
  }

  deleteContent(id: number): Observable<void> {
    return this.api.delete<void>(`/api/contents/${id}`);
  }
}
