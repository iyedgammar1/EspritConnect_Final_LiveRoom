import { ContractType, OpportunityStatus, OpportunityType } from './enums';

export interface CompanyDTO {
  id: number;
  name: string;
  sector?: string;
  size?: string;
  website?: string;
  logoUrl?: string;
  description?: string;
  verified: boolean;
  opportunitiesCount: number;
}

export interface CategoryDTO {
  id: number;
  name: string;
  description?: string;
}

export interface OpportunityListDTO {
  id: number;
  title: string;
  type: OpportunityType;
  contractType?: ContractType;
  location?: string;
  salary?: number;
  status: OpportunityStatus;
  postedAt: string;
  expiresAt: string;
  companyName: string;
  companyLogoUrl?: string;
  companyVerified?: boolean;
  categoryName?: string;
  applicationsCount: number;
}

export interface OpportunityDetailDTO extends OpportunityListDTO {
  description: string;
  company: CompanyDTO;
  category?: CategoryDTO;
  postedById: number;
  postedByName: string;
  alreadyApplied: boolean;
  bookmarked: boolean;
}

export interface OpportunityCreateRequest {
  title: string;
  description: string;
  type: OpportunityType;
  contractType?: ContractType;
  location?: string;
  salary?: number;
  companyId: number;
  categoryId?: number;
  expiresAt: string;
}

export interface OpportunitySearchCriteria {
  keyword?: string;
  type?: OpportunityType;
  contractType?: ContractType;
  location?: string;
  companyId?: number;
  categoryId?: number;
  minSalary?: number;
  maxSalary?: number;
}

export interface Page<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  size: number;
  number: number;
  first: boolean;
  last: boolean;
}
