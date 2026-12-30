import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { AuthService } from './auth.service';
import { ApiService } from './api.service';
import { FeedbackWorkspace } from './feedback-workspace';

describe('Assistance workspace',()=>{
 const id='a500f800-60d4-4d5a-8e06-80cae131c1e1';
 const feedback={id,titre:'Excellent atelier',commentaire:'Très utile et clair.',note:5,sentiment:'POSITIF',modifiable:true};
 const complaint={id,reference:'REC-261230-DEMO',titre:'Accès au cours',description:'Le cours ne s’ouvre pas.',categorie:'TECHNIQUE',priorite:'HAUTE',statut:'OUVERTE',modifiable:true};
 async function setup(admin:boolean){
  await TestBed.configureTestingModule({imports:[FeedbackWorkspace],providers:[
   {provide:AuthService,useValue:{can:()=>admin}},
   {provide:ApiService,useValue:{list:async(path:string)=>({rows:path.startsWith('feedbacks')?[feedback]:path.startsWith('reclamations')?[complaint]:[],total:1}),request:async()=>[]}}
  ]}).compileComponents();
  const fixture=TestBed.createComponent(FeedbackWorkspace);fixture.detectChanges();await fixture.componentInstance.load();await fixture.whenStable();fixture.detectChanges();return fixture;
 }
 it('shows student feedback and own complaint without technical identifiers',async()=>{
  const fixture=await setup(false);expect(fixture.nativeElement.textContent).toContain('Excellent atelier');fixture.componentInstance.changeTab('complaints');fixture.detectChanges();const text=fixture.nativeElement.textContent;
  expect(text).toContain('REC-261230-DEMO');expect(text).not.toContain(id);expect(text).not.toContain('Traiter');expect(text).not.toContain('RabbitMQ');
 });
 it('offers the administrator a treatment workflow and masks backend errors',async()=>{
  const fixture=await setup(true);expect(fixture.componentInstance.tab()).toBe('complaints');expect(fixture.nativeElement.textContent).toContain('Traiter');expect(fixture.componentInstance.nextStates(complaint)).toEqual(['OUVERTE','EN_COURS']);
  expect(fixture.componentInstance.message(new Error('HTTP 500 · database '+id))).not.toContain(id);
 });
});