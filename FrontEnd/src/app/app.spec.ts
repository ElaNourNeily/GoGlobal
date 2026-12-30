import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { App } from './app';
import { AuthService } from './auth.service';
import { ApiService } from './api.service';

describe('SkillForge frontend', () => {
  let fakeAuth: {
    ready: ReturnType<typeof signal<boolean>>;
    authenticated: ReturnType<typeof signal<boolean>>;
    username: ReturnType<typeof signal<string>>;
    fullName: ReturnType<typeof signal<string>>;
    roles: ReturnType<typeof signal<string[]>>;
    subject: ReturnType<typeof signal<string>>;
    error: ReturnType<typeof signal<string>>;
    roleLabel: ReturnType<typeof signal<string>>;
    init: () => Promise<void>;
    can: (roles?: readonly string[]) => boolean;
  };
  beforeEach(async () => {
    fakeAuth = {
      ready: signal(true), authenticated: signal(false), username: signal('demo'),
      fullName: signal('Demo User'), roles: signal(['STUDENT']), subject: signal('abc'), error: signal(''),
      roleLabel: signal('Étudiant'), init: async () => {},
      can: (roles?: readonly string[]) => fakeAuth.authenticated() &&
        (!roles?.length || fakeAuth.roles().includes('ADMIN') || roles.some(r => fakeAuth.roles().includes(r))),
    };
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [
        {provide:AuthService,useValue:fakeAuth},
        {provide:ApiService,useValue:{list:async()=>({rows:[],total:0}),request:async()=>({})}},
      ],
    }).compileComponents();
  });

  it('renders a branded Keycloak login entry', async () => {
    const fixture=TestBed.createComponent(App);
    fixture.detectChanges();
    await fixture.whenStable();
    expect(fixture.nativeElement.textContent).toContain('Se connecter avec Keycloak');
    expect(fixture.nativeElement.textContent).toContain('Créer un compte étudiant');
  });

  it('shows five connected service cards after authenticated API responses',async()=>{
    fakeAuth.authenticated.set(true);
    const fixture=TestBed.createComponent(App);
    fixture.detectChanges(); await fixture.componentInstance.refreshDashboard(); await fixture.whenStable(); fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('5 / 5 services disponibles');
    expect(fixture.componentInstance.onlineCount()).toBe(5);
  });

  it('shows catalogue management only for staff with the right role',async()=>{
    fakeAuth.authenticated.set(true);
    const fixture=TestBed.createComponent(App);
    fixture.detectChanges();await fixture.whenStable();
    fixture.componentInstance.navigate('catalogue');
    expect(fixture.componentInstance.canCreate()).toBe(false);
    fakeAuth.roles.set(['TEACHER']);
    expect(fixture.componentInstance.canCreate()).toBe(true);
  });

  it('never renders a UUID in resource table, detail or human-readable error',async()=>{
    fakeAuth.authenticated.set(true);
    const fixture=TestBed.createComponent(App);
    fixture.detectChanges(); await fixture.whenStable();
    const app=fixture.componentInstance;
    app.section.set('ateliers'); app.resourceId.set('ateliers');
    const uuid='e402fcb3-40da-41cf-9129-3a7036f1bb11';
    const other='54fc75e9-95b9-4747-8720-f1564f691e94';
    const row={id:uuid,titre:'Atelier Java',formationRef:other,responsableId:other,salle:'Salle 18',debut:'2026-12-31T09:00:00',fin:'2026-12-31T11:00:00',capacite:12,description:'Référence technique '+uuid};
    app.rows.set([row]); app.total.set(1); app.openDetails(row);
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Atelier Java');
    expect(fixture.nativeElement.textContent).not.toContain(uuid);
    expect(fixture.nativeElement.textContent).not.toContain(other);
    expect(fixture.nativeElement.textContent).not.toContain('Copier');
    expect(app.message(new Error('Erreur '+uuid))).not.toContain(uuid);
  });
});




