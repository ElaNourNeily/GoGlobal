import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { AuthService } from './auth.service';
import { ApiService } from './api.service';
import { PortfolioWorkspace } from './portfolio-workspace';

describe('Portfolio workspace privacy and presentation', () => {
 const uuid='e402fcb3-40da-41cf-9129-3a7036f1bb11';
 const fingerprint='a'.repeat(64);
 const dossier={portfolio:{id:uuid,userId:uuid,publie:true,visibilite:'PUBLIQUE'},realisations:[{realisation:{id:uuid,type:'PROJET',sourceRef:'API Spring Boot',brouillon:false},preuves:[{id:uuid,lien:'https://example.invalid/api.md',empreinte:fingerprint,empreinteFormatValide:true}]}],certificats:[{id:uuid,typeCertification:'Backend Java',code:'SF-DEMO-TEST',statut:'ACTIF',versionRegles:1}],acquis:{resultatsValides:[uuid],defisTermines:1,ateliersTermines:0}};
 const decision={eligible:true,versionRegles:7,motifs:['Nombre minimal de preuves atteint : 1/1','Résultat confirmé par MS4','backend stack '+uuid]};
 async function setup(staff:boolean){
  await TestBed.configureTestingModule({imports:[PortfolioWorkspace],providers:[
   {provide:AuthService,useValue:{can:()=>staff,fullName:signal('Demo User'),subject:signal(uuid)}},
   {provide:ApiService,useValue:{request:async(path:string)=>path==='portfolios/espace'?{dossiers:[dossier],acquis:dossier.acquis}:path==='portfolios/revision'?[dossier]:path==='certificats/eligibilite'?decision:[],list:async()=>({rows:[],total:0})}}
  ]}).compileComponents();
  const fixture=TestBed.createComponent(PortfolioWorkspace);fixture.detectChanges();await fixture.componentInstance.load();await fixture.whenStable();fixture.detectChanges();return fixture;
 }
 const noInternals=(value:string)=>{expect(value).not.toMatch(/RabbitMQ|\bMS[1-6]\b|SHA-256|OpenFeign|Keycloak|Eureka|Version 7|backend stack/i);expect(value).not.toContain(uuid);expect(value).not.toContain(fingerprint);};
 it('shows learner accomplishments without technical identifiers or architecture',async()=>{
  const fixture=await setup(false);const text=fixture.nativeElement.textContent;
  expect(text).toContain('API Spring Boot');expect(text).toContain('api.md');expect(text).toContain('Mes activités validées');noInternals(text);expect(text).not.toContain('Dossiers de certification');
  fixture.componentInstance.changeTab('review');expect(fixture.componentInstance.tab()).toBe('mine');
  fixture.componentInstance.changeTab('certs');fixture.detectChanges();expect(fixture.nativeElement.textContent).toContain('Backend Java');expect(fixture.nativeElement.textContent).not.toContain('SF-DEMO-TEST');
  fixture.componentInstance.toggleCode(dossier.certificats[0]);fixture.detectChanges();expect(fixture.nativeElement.textContent).toContain('SF-DEMO-TEST');
 });
 it('shows business-focused certification management without internal jargon',async()=>{
  const fixture=await setup(true);expect(fixture.nativeElement.textContent).toContain('Dossiers de certification');expect(fixture.componentInstance.tab()).toBe('review');expect(fixture.nativeElement.textContent).toContain('Examiner et certifier');noInternals(fixture.nativeElement.textContent);
  fixture.componentInstance.changeTab('criteria');fixture.detectChanges();expect(fixture.nativeElement.textContent).toContain('Critères de certification');noInternals(fixture.nativeElement.textContent);
 });
 it('shows human-readable eligibility results, hides fingerprints and sanitizes backend errors',async()=>{
  const fixture=await setup(false);const component=fixture.componentInstance;
  component.open('eligibility',dossier);component.decision.set(decision);fixture.detectChanges();expect(fixture.nativeElement.textContent).toContain('1 évaluation confirmée');noInternals(fixture.nativeElement.textContent);
  expect(component.message(new Error('HTTP 500 · jdbc://localhost:3306/private '+uuid))).toBe('Une erreur temporaire est survenue. Veuillez réessayer.');
  component.close();component.open('proof',dossier,dossier.realisations[0]);component.form['empreinte']=fingerprint;fixture.detectChanges();noInternals(fixture.nativeElement.textContent);expect(fixture.nativeElement.querySelector('input[name="hash"]')).toBeNull();
 });
});
