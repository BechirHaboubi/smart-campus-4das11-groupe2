import { HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { ClaimDto, HandoverDto, ItemDto, ItemStatus, ItemType, MatchDto } from '../models/campus.models';
import { ApiService } from './api.service';

export interface ItemFilters {
  type?: ItemType | '';
  status?: ItemStatus | '';
  q?: string;
  category?: string;
  from?: string;
  to?: string;
}

@Injectable({
  providedIn: 'root',
})
export class ItemsService {
  private readonly api = inject(ApiService);

  // Objets
  listItems(filters: ItemFilters = {}): Observable<ItemDto[]> {
    let params = new HttpParams();
    for (const [key, value] of Object.entries(filters)) {
      if (value) {
        params = params.set(key, value);
      }
    }
    return this.api.get<ItemDto[]>('/api/items', params);
  }

  getItem(id: string): Observable<ItemDto> {
    return this.api.get<ItemDto>(`/api/items/${encodeURIComponent(id)}`);
  }

  createItem(item: ItemDto): Observable<ItemDto> {
    return this.api.post<ItemDto>('/api/items', item);
  }

  updateItem(id: string, item: ItemDto): Observable<ItemDto> {
    return this.api.put<ItemDto>(`/api/items/${encodeURIComponent(id)}`, item);
  }

  deleteItem(id: string): Observable<void> {
    return this.api.delete<void>(`/api/items/${encodeURIComponent(id)}`);
  }

  // Remise (handover)
  addHandover(itemId: string, handover: HandoverDto): Observable<ItemDto> {
    return this.api.post<ItemDto>(`/api/items/${encodeURIComponent(itemId)}/handover`, handover);
  }

  deleteHandover(itemId: string): Observable<ItemDto> {
    return this.api.delete<ItemDto>(`/api/items/${encodeURIComponent(itemId)}/handover`);
  }

  // Correspondances (matches)
  findMatches(itemId: string): Observable<MatchDto[]> {
    return this.api.get<MatchDto[]>(`/api/matches/${encodeURIComponent(itemId)}`);
  }

  // Réclamations (claims)
  listClaims(): Observable<ClaimDto[]> {
    return this.api.get<ClaimDto[]>('/api/claims');
  }

  listClaimsByItem(itemId: string): Observable<ClaimDto[]> {
    return this.api.get<ClaimDto[]>(`/api/claims/item/${encodeURIComponent(itemId)}`);
  }

  listClaimsByClaimant(claimantId: string): Observable<ClaimDto[]> {
    return this.api.get<ClaimDto[]>(`/api/claims/claimant/${encodeURIComponent(claimantId)}`);
  }

  createClaim(claim: ClaimDto): Observable<ClaimDto> {
    return this.api.post<ClaimDto>('/api/claims', claim);
  }

  approveClaim(claimId: string, decidedBy: string): Observable<ClaimDto> {
    return this.api.put<ClaimDto>(`/api/claims/${encodeURIComponent(claimId)}/approve`, { decidedBy });
  }

  rejectClaim(claimId: string, decidedBy: string): Observable<ClaimDto> {
    return this.api.put<ClaimDto>(`/api/claims/${encodeURIComponent(claimId)}/reject`, { decidedBy });
  }

  deleteClaim(claimId: string): Observable<void> {
    return this.api.delete<void>(`/api/claims/${encodeURIComponent(claimId)}`);
  }
}
