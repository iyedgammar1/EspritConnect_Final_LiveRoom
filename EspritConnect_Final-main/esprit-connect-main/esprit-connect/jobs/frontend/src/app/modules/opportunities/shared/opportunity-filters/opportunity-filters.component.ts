import { Component, EventEmitter, Output } from '@angular/core';
import { FormBuilder, FormGroup, ReactiveFormsModule } from '@angular/forms';
import { OpportunitySearchCriteria } from '../../models/opportunity.model';
import { ContractType, OpportunityType } from '../../models/enums';

@Component({
  selector: 'app-opportunity-filters',
  standalone: true,
  imports: [ReactiveFormsModule],
  templateUrl: './opportunity-filters.component.html',
  styleUrl: './opportunity-filters.component.scss'
})
export class OpportunityFiltersComponent {
  @Output() filterChange = new EventEmitter<OpportunitySearchCriteria>();

  readonly opportunityTypes = Object.values(OpportunityType);
  readonly contractTypes = Object.values(ContractType);

  form: FormGroup;

  constructor(fb: FormBuilder) {
    this.form = fb.group({
      keyword: [''],
      type: [''],
      contractType: [''],
      location: [''],
      minSalary: [null]
    });
  }

  apply(): void {
    const v = this.form.value;
    const criteria: OpportunitySearchCriteria = {
      keyword: v.keyword || undefined,
      type: v.type || undefined,
      contractType: v.contractType || undefined,
      location: v.location || undefined,
      minSalary: v.minSalary ?? undefined
    };
    this.filterChange.emit(criteria);
  }

  reset(): void {
    this.form.reset({ keyword: '', type: '', contractType: '', location: '', minSalary: null });
    this.filterChange.emit({});
  }
}
