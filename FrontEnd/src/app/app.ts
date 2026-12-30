import { CommonModule } from '@angular/common';
import { Component, computed, effect, inject, signal, untracked } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { AuthService } from './auth.service';
import { ApiService, Row } from './api.service';
import { Action, Column, Field, Group, Resource, groups, resources } from './resources';
import { Icon } from './icon';
import { PortfolioWorkspace } from './portfolio-workspace';
import { FeedbackWorkspace } from './feedback-workspace';

interface Modal { title: string; subtitle: string; fields: Field[]; method: string; path: string; fixed: Record<string, unknown>; mode?: 'quiz'|'result'; }
interface ServiceCard { group: Group; count?: number; online: boolean; preview: Row[]; }
interface Choice { id: string|number; label: string; }

@Component({
  selector:'app-root',
  standalone:true,
  imports:[CommonModule,FormsModule,Icon,PortfolioWorkspace,FeedbackWorkspace],
  templateUrl:'./app.html',
  styleUrl:'./app.css',
})
export class App {
  readonly auth = inject(AuthService);
  private api = inject(ApiService);
  readonly groups = groups;
  readonly section = signal('dashboard');
  readonly resourceId = signal('formations');
  readonly mobileNav = signal(false);
  readonly loading = signal(false);
  readonly dashboardLoading = signal(false);
  readonly rows = signal<Row[]>([]);
  readonly total = signal(0);
  readonly query = signal('');
  readonly statusFilter = signal('ALL');
  readonly APIError = signal('');
  readonly toast = signal<{message:string;kind:'success'|'error'}|null>(null);
  readonly cards = signal<ServiceCard[]>(groups.map(group=>({group,online:false,preview:[]})));
  readonly modal = signal<Modal|null>(null);
  readonly detail = signal<Row|null>(null);
  readonly result = signal<{title:string;data:any}|null>(null);
  readonly confirm = signal<{title:string;description:string;run:()=>Promise<void>}|null>(null);
  readonly quiz = signal<{title:string;tentativeId:string;evaluationId:string;questions:Row[]}|null>(null);
  readonly quizResult = signal<Row|null>(null);
  readonly busy = signal(false);
  readonly modalError = signal('');
  readonly lookupOptions = signal<Record<string,Choice[]>>({});
  private referenceNames=signal<Record<string,string>>({});
  private people=new Map<string,string>();
  readonly optionKeys=['A','B','C','D'];
  private formContext?:Row;
  readonly lookupsLoading = signal(false);
  form: Record<string, any> = {};
  answers: Record<string,string> = {};
  private listSeq=0;
  private toastTimer?: ReturnType<typeof setTimeout>;

  readonly resource = computed(()=>resources.find(r=>r.id===this.resourceId())!);
  readonly group = computed(()=>groups.find(g=>g.id===this.section()));
  readonly tabs = computed(()=>resources.filter(r=>r.group===this.section() && this.allowed(r.viewRoles)));
  readonly available = computed(()=>this.rows().filter(row=>{
    const query=this.query().trim().toLocaleLowerCase();
    const status=this.statusFilter();
    return (status==='ALL'||String(row['statut']??'')===status) && (!query||Object.entries(row).some(([key,v])=>typeof v!=='object'&&this.displayField(key,v).toLocaleLowerCase().includes(query)));
  }));
  readonly statuses = computed(()=>[...new Set(this.rows().map(row=>String(row['statut']??'')).filter(Boolean))]);
  readonly onlineCount = computed(()=>this.cards().filter(card=>card.online).length);
  readonly initials = computed(()=>this.auth.fullName().split(/[\s_-]+/).filter(Boolean).map(v=>v[0]).slice(0,2).join('').toUpperCase()||'SF');
  readonly student = computed(()=>this.auth.can(['STUDENT'])&&!this.auth.can(['TEACHER','ORGANIZER','WORKSHOP_MANAGER','CERTIFIER']));
  readonly firstName = computed(()=>this.auth.fullName().split(/[\s_-]+/)[0] || 'Membre');

  constructor() {
    effect(()=>{
      if(this.auth.authenticated()) untracked(()=>{void this.refreshDashboard();});
    });
    void this.auth.init();
  }

  allowed(roles?: string[]) { return this.auth.can(roles); }
  navigate(id:string) {
    this.mobileNav.set(false); this.closeAll(); this.section.set(id);
    if(id==='dashboard'){void this.refreshDashboard();return;}
    const group=groups.find(g=>g.id===id);
    if(group && !['portfolio','assistance'].includes(id)) this.selectResource(group.defaultResource);
  }
  selectResource(id:string) {
    this.resourceId.set(id);this.query.set('');this.statusFilter.set('ALL');this.detail.set(null);
    void this.load();
  }

  listPath(r:Resource):string {
    let path=r.listPath||r.path;
    if(this.student()) {
      if(r.id==='formations')path+='?statut=PUBLIEE';
      if(r.id==='participations')path+='?userId='+encodeURIComponent(this.auth.subject());
      if(r.id==='reservations')path+='?etudiantId='+encodeURIComponent(this.auth.subject());
      if(r.id==='tentatives')path+='?userId='+encodeURIComponent(this.auth.subject());
    }
    return path+(path.includes('?')?'&':'?')+'size=100';
  }
  private scopedRows(r:Resource, rows:Row[]):Row[]{
    if(!this.student())return rows;
    if(r.id==='reservations')return rows.filter(z=>z['etudiantId']===this.auth.subject());
    if(r.id==='participations')return rows.filter(z=>z['userId']===this.auth.subject());
    if(r.id==='evaluations'||r.id==='formations')return rows.filter(z=>z['statut']==='PUBLIEE');
    return rows;
  }
  private async listModuleResources(){
    const modules=await this.api.list('modules?size=100');
    const results=await Promise.all(modules.rows.map(module=>this.api.list('ressources?moduleId='+encodeURIComponent(String(module['id'])))));
    const rows=results.flatMap(page=>page.rows);
    return {rows,total:rows.length};
  }
  async load(){
    const seq=++this.listSeq, r=this.resource();
    this.loading.set(true);this.APIError.set('');this.rows.set([]);
    try{
      const page=r.id==='ressources'?await this.listModuleResources():await this.api.list(this.listPath(r));
      if(seq!==this.listSeq)return;
      const scoped=this.scopedRows(r,page.rows);this.rememberRows(r.id,scoped);this.rows.set(scoped);void this.hydrateReferences(r,scoped);
      this.total.set(scoped.length===page.rows.length?page.total:scoped.length);
    }catch(error){if(seq===this.listSeq){this.APIError.set(this.message(error));this.total.set(0);}}
    finally{if(seq===this.listSeq)this.loading.set(false);}
  }
  async refreshDashboard(){
    if(!this.auth.authenticated())return;
    this.dashboardLoading.set(true);
    const cards=await Promise.all(groups.map(async group=>{
      try {
        const r=resources.find(item=>item.id===group.defaultResource)!;
        const p=await this.api.list(this.listPath(r)); const preview=this.scopedRows(r,p.rows);this.rememberRows(r.id,preview);
        return {group,online:true,count:preview.length===p.rows.length?p.total:preview.length,preview:preview.slice(0,3)};
      } catch {return {group,online:false,preview:[] as Row[]};}
    }));
    this.cards.set(cards);this.dashboardLoading.set(false);
  }
  refresh(){this.section()==='dashboard'?void this.refreshDashboard():void this.load();}
  label(key:string){
    const dict:Record<string,string>={id:'Identifiant',titre:'Titre',description:'Description',niveau:'Niveau',categorie:'Catégorie',statut:'Statut',version:'Version',versionPubliee:'Version publiée',nombreModules:'Modules',dureeEstimeeHeures:'Durée (h)',dateDebut:'Date de début',dateFin:'Date de fin',formationId:'Formation',formationRef:'Formation',requisId:'Formation requise',moduleId:'Module',competitionId:'Compétition',defiId:'Défi',atelierId:'Atelier',creneauId:'Créneau',salleId:'Salle',evaluationId:'Évaluation',evaluationRef:'Évaluation',userId:'Participant',etudiantId:'Étudiant',responsableId:'Responsable',portfolioId:'Portfolio',realisationId:'Réalisation',sourceRef:'Acquis associé',scoreMinimum:'Score minimum',score:'Score',typeCertification:'Type',datePublication:'Publication',visibilite:'Visibilité',publie:'Publié',ordre:'Ordre',enonce:'Énoncé',options:'Options',motifs:'Motifs',eligible:'Éligible',code:'Code du certificat',createdAt:'Créé le',updatedAt:'Modifié le'};
    return dict[key]||key.replace(/([A-Z])/g,' $1').replace(/^./,c=>c.toUpperCase());
  }
  private readonly refTypes:Record<string,string>={formationId:'formations',formationRef:'formations',requisId:'formations',moduleId:'modules',competitionId:'competitions',defiId:'defis',atelierId:'ateliers',creneauId:'creneaux',salleId:'salles',evaluationId:'evaluations',evaluationRef:'evaluations',portfolioId:'portfolios',realisationId:'realisations',tentativeId:'tentatives',resultatId:'tentatives'};
  private readonly refLabels:Record<string,string>={formationId:'Formation associée',formationRef:'Formation associée',requisId:'Formation requise',moduleId:'Module associé',competitionId:'Compétition associée',defiId:'Défi associé',atelierId:'Atelier associé',creneauId:'Créneau planifié',salleId:'Salle associée',evaluationId:'Évaluation associée',evaluationRef:'Évaluation associée',portfolioId:'Portfolio associé',realisationId:'Réalisation associée',tentativeId:'Tentative enregistrée',resultatId:'Résultat associé',sourceRef:'Acquis associé'};
  private isUuid(value:unknown):boolean {return typeof value==='string'&&/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(value);}
  publicText(value:unknown):string{
    const text=String(value??'');
    return text.replace(/[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}/gi, id=>id===this.auth.subject()?'Vous':this.referenceNames()[id]||'référence associée');
  }
  private personLabel(value:unknown):string{
    const key=String(value??'');
    if(!key)return '—';
    if(key===this.auth.subject())return 'Vous';
    if(!this.people.has(key))this.people.set(key,'Participant '+(this.people.size+1));
    return this.people.get(key)!;
  }
  private naturalName(row:Row,type:string,index:number):string{
    const direct=row['titre']||row['nom']||row['enonce']||row['typeCertification']||row['code'];
    if(direct&&!this.isUuid(direct))return this.publicText(direct);
    if(type==='realisations'&&row['sourceRef']&&!this.isUuid(row['sourceRef'])&&!/^\d+$/.test(String(row['sourceRef'])))return this.publicText(row['sourceRef']);
    if(type==='tentatives')return 'Tentative '+(index+1)+(row['score']!==undefined?' · '+row['score']+' %':'');
    if(type==='portfolios')return 'Portfolio '+(index+1)+(row['visibilite']?' · '+this.publicText(row['visibilite']):'');
    const singular=resources.find(r=>r.id===type)?.singular||'Élément';
    return singular.charAt(0).toUpperCase()+singular.slice(1)+' '+(index+1);
  }
  private rememberRows(type:string,rows:Row[]){
    const names={...this.referenceNames()};
    rows.forEach((row,index)=>{
      if(row['id']!==undefined&&row['id']!==null){
        const id=String(row['id']);const label=this.naturalName(row,type,index);
        names[type+':'+id]=label;
        if(this.isUuid(id))names[id]=label;
      }
      for(const person of ['userId','etudiantId','responsableId'])if(row[person])this.personLabel(row[person]);
    });
    this.referenceNames.set(names);
  }
  private async hydrateReferences(r:Resource,rows:Row[]){
    const types=new Set<string>();
    for(const col of r.columns){if(this.refTypes[col.key])types.add(this.refTypes[col.key]);}
    for(const row of rows){for(const key of Object.keys(row))if(this.refTypes[key]&&row[key])types.add(this.refTypes[key]);}
    types.delete(r.id);types.delete('creneaux');
    await Promise.all([...types].map(async type=>{
      const def=resources.find(x=>x.id===type);if(!def)return;
      try{const p=await this.api.list(this.listPath(def));this.rememberRows(type,this.scopedRows(def,p.rows));}catch{/* Use a friendly fallback when the referenced service is unavailable. */}
    }));
  }
  referenceLabel(key:string,value:unknown):string{
    if(value===null||value===undefined||value==='')return '—';
    if(['userId','etudiantId','responsableId'].includes(key))return this.personLabel(value);
    const id=String(value), type=key==='id'?this.resourceId():this.refTypes[key];
    return (type?this.referenceNames()[type+':'+id]:undefined)||this.referenceNames()[id]||this.refLabels[key]||(key==='id'?'Élément':'Référence associée');
  }
  title(row:Row):string{
    const direct=row['titre']||row['nom']||row['enonce']||row['typeCertification']||row['code'];
    if(direct)return this.publicText(direct);
    if(row['sourceRef']&&!this.isUuid(row['sourceRef'])&&!/^\d+$/.test(String(row['sourceRef'])))return this.publicText(row['sourceRef']);
    if(row['id']!==undefined)return this.referenceLabel('id',row['id']);
    if(row['rang']!==undefined)return 'Rang '+row['rang'];
    return 'Élément';
  }
  displayField(key:string,value:unknown):string{
    if(value===null||value===undefined||value==='')return '—';
    if(key==='sourceRef'&&!this.isUuid(value)&&!/^\d+$/.test(String(value)))return this.publicText(value);
    if(key==='id'||this.refTypes[key]||['userId','etudiantId','responsableId','sourceRef'].includes(key))return this.referenceLabel(key,value);
    return this.display(value);
  }
  display(value:unknown,col?:Column):string {
    if(value===null||value===undefined||value==='')return '—';
    if(col?.kind==='date'){const dt=new Date(String(value));return isNaN(dt.valueOf())?this.publicText(value):dt.toLocaleString('fr-FR',{dateStyle:'medium',timeStyle:'short'});}
    if(col?.kind==='boolean'||typeof value==='boolean')return value?'Oui':'Non';
    if(col?.kind==='id')return this.referenceLabel(col.key,value); if(col?.key==='sourceRef')return this.displayField(col.key,value);
    if(Array.isArray(value))return value.length+' élément(s)';
    if(typeof value==='object')return 'Informations associées';
    return this.publicText(value).replace(col?.kind==='status'?/_/g:/^$/g,' ');
  }
  badge(value:unknown):string {const s=String(value||'');if(/PUBLIE|VALIDEE|CONFIRMEE|ACTIF|OUVERTE|PRESENT|DEBUTANT/.test(s)&&!s.includes('NON'))return 'positive';if(/ANNU|ARCHIVE|REVOQU|ABSENT|ERREUR/.test(s))return 'negative';if(/BROUILLON|SOUMIS|MOYEN|INTERMEDIAIRE|INSCRIT/.test(s))return 'neutral';return 'accent';}
  message(error:unknown){return this.publicText(error instanceof Error?error.message:String(error));}
  notify(message:string,kind:'success'|'error'='success'){this.toast.set({message:this.publicText(message),kind});clearTimeout(this.toastTimer);this.toastTimer=setTimeout(()=>this.toast.set(null),4800);}
  idValue(row:Row){return String(row['id']??'');}
  objectEntries(value:any):[string,any][]{return value&&typeof value==='object'&&!Array.isArray(value)?Object.entries(value):[];}
  presentResultRows(value:any):Row[]{if(Array.isArray(value))return value.filter(x=>x&&typeof x==='object');const list=value?.content??value?.items??value?.data??value?.etapes??value?.manches;return Array.isArray(list)?list:[];}
  simpleDetails(row:Row){return Object.entries(row).filter(([key,value])=>!['id','description','titre','nom','modules','ressources','options','reponses'].includes(key)&&value!==null&&value!==undefined&&typeof value!=='object');}
  complexDetails(row:Row){return Object.entries(row).filter(([key,value])=>value!==null&&typeof value==='object'&&key!=='id');}
  isArray(x:any):boolean{return Array.isArray(x);}
  isObject(x:any):boolean{return !!x&&typeof x==='object'&&!Array.isArray(x);}
  safeLink(value:unknown):string|null{try{const url=new URL(String(value));return ['http:','https:'].includes(url.protocol)?url.href:null;}catch{return null;}}
  
  openDetails(row:Row){this.detail.set(row);}
  closeAll(){this.detail.set(null);this.modal.set(null);this.result.set(null);this.confirm.set(null);this.quiz.set(null);this.quizResult.set(null);this.modalError.set('');}
  canCreate(){const r=this.resource();return !!r.fields?.length&&this.allowed(r.createRoles);}
  canEdit(){const r=this.resource();return r.edit&&this.allowed(r.editRoles);}
  canRemove(){const r=this.resource();return r.remove&&this.allowed(r.deleteRoles);}
  actions(row:Row){
    return (this.resource().actions||[]).filter(action=>{
      if(!this.allowed(action.roles))return false;
      if(action.label==='Publier'&&['PUBLIEE','PUBLIE','ACTIF'].includes(String(row['statut']))&&row['version']===row['versionPubliee'])return false;
      if(action.label==='S’inscrire'&&row['statut']&&row['statut']!=='PUBLIE'&&row['statut']!=='EN_COURS')return false;
      if(action.mode==='quiz'&&row['statut']!=='PUBLIEE')return false;
      if(action.label==='Annuler'&&['ANNULEE','ANNULE'].includes(row['statut']))return false;
      if(action.label==='Réactiver'&&row['statut']!=='ANNULEE')return false;
      return true;
    });
  }
  private pathFor(path:string,row:Row){return path.replace(/\{([A-Za-z0-9_]+)\}/g,(_,key)=>encodeURIComponent(String(row[key]??'')));}
  private fixedFor(fixed:Record<string,unknown>|undefined,row:Row):Record<string,unknown>{
    return Object.fromEntries(Object.entries(fixed||{}).map(([k,v])=>[k,v==='@me'?this.auth.subject():v==='@id'?row['id']:v]));
  }
  private localDate(days:number){const date=new Date();date.setDate(date.getDate()+days);date.setMinutes(0,0,0);const x=new Date(date.getTime()-date.getTimezoneOffset()*60000);return x.toISOString().slice(0,16);}
  private defaultValue(field:Field,row?:Row):any{
    if(row&&row[field.key]!==undefined&&row[field.key]!==null){const v=row[field.key];return field.type==='json'?JSON.stringify(v,null,2):field.type==='options'?(typeof v==='string'?this.parseOptions(v):{...v}):field.type==='csv'&&Array.isArray(v)?v.join(', '):field.type==='datetime-local'?String(v).slice(0,16):v;}
    if(field.initial==='@me')return this.auth.subject();
    if(field.initial!==undefined)return field.initial;
    if(field.type==='datetime-local')return this.localDate(/fin|limite/i.test(field.key)?2:1);
    if(field.type==='checkbox')return false;
    if(field.type==='multiLookup')return [];
    if(field.type==='options')return {A:'',B:'',C:'',D:''};
    return '';
  }
  private openModal(form:Modal,row?:Row){
    this.detail.set(null);this.result.set(null);this.form={};this.formContext=row;
    for(const field of form.fields)this.form[field.key]=this.defaultValue(field,row);
    this.modalError.set('');this.modal.set(form);this.lookupOptions.set({});
    void this.fetchLookups(form.fields,row);
  }
  private parseOptions(text:string):Record<string,string>{try{return JSON.parse(text);}catch{return {A:text,B:'',C:'',D:''};}}
  updateOption(key:string,option:string,value:string){
    this.form[key]={...(this.form[key]||{}),[option]:value};
  }
  sourceIsText(){return ['PROJET','AUTRE'].includes(this.form['type']);}
  private sourcePath():string|undefined {
    return ({FORMATION:'formations?statut=PUBLIEE',EVALUATION:'evaluations',COMPETITION:'competitions',ATELIER:'ateliers'} as Record<string,string>)[this.form['type']];
  }
  async updateField(field:Field,value:any){
    this.form[field.key]=value;
    if(field.key==='type'&&this.modal()?.fields.some(f=>f.type==='source')){
      this.form['sourceRef']='';
      await this.fetchLookups(this.modal()!.fields,this.formContext);
    }
  }
  isChecked(key:string,id:string|number):boolean{return Array.isArray(this.form[key])&&this.form[key].includes(id);}
  toggleChoice(key:string,id:string|number,checked:boolean){
    const current=Array.isArray(this.form[key])?this.form[key]:[];
    this.form[key]=checked?[...new Set([...current,id])]:current.filter((v:any)=>v!==id);
  }
  private async fetchLookups(fields:Field[],context?:Row){
    this.lookupsLoading.set(true);
    const list=await Promise.all(fields.filter(field=>field.lookup||field.type==='source').map(async field=>{
      try{
        let path=field.type==='source'?this.sourcePath():field.lookup;
        if(!path)return [field.key,[]] as [string,Choice[]];
        path=path.replace(/\{id\}/g,()=>encodeURIComponent(String(context?.['id']??'')));
        const type=path.split('?')[0].split('/')[0];
        const page=await this.api.list(path+(path.includes('?')?'&':'?')+'size=100');
        let rows=page.rows;
        if(field.key==='resultatIds')rows=rows.filter(row=>row['statut']==='VALIDEE');
        if(field.key==='presents')rows=rows.filter(row=>row['atelierId']===context?.['id']&&row['statut']==='CONFIRMEE');
        this.rememberRows(type,rows);
        const choices=rows.map((row,index)=>{
          const id=row[field.lookupValue||'id'];
          const label=field.lookupValue==='etudiantId'?this.personLabel(id):
             field.key==='resultatIds'?this.referenceLabel('evaluationId',row['evaluationId'])+' · '+(row['score']??0)+' % ('+(index+1)+')':
             this.naturalName(row,type,index);
          return {id,label};
        }).filter(choice=>choice.id!==null&&choice.id!==undefined);
        return [field.key,choices] as [string,Choice[]];
      }catch{return [field.key,[]] as [string,Choice[]];}
    }));
    this.lookupOptions.set(Object.fromEntries(list));this.lookupsLoading.set(false);
  }
  create(){const r=this.resource();this.openModal({title:'Ajouter '+r.singular,subtitle:r.title,fields:r.fields||[],method:'POST',path:r.path,fixed:{}});}
  edit(row:Row){
    const r=this.resource();const immutable:Record<string,string[]>={modules:['formationId'],ressources:['moduleId'],defis:['competitionId'],realisations:['portfolioId']};
    const fields=(r.fields||[]).filter(f=>!immutable[r.id]?.includes(f.key));
    this.openModal({title:'Modifier '+r.singular,subtitle:this.title(row),fields,method:'PATCH',path:r.path+'/'+encodeURIComponent(this.idValue(row)),fixed:{}},row);
  }
  remove(row:Row){const r=this.resource();this.detail.set(null);this.confirm.set({title:'Supprimer '+r.singular+' ?',description:this.title(row)+' sera supprimé(e) si les règles métier le permettent.',run:async()=>{await this.api.request(r.path+'/'+encodeURIComponent(this.idValue(row)),'DELETE');await this.load();this.notify('Suppression effectuée.');}});}
  async action(action:Action,row:Row){
    const path=this.pathFor(action.url,row), fixed=this.fixedFor(action.fixed,row);
    if(action.fields?.length){this.openModal({title:action.label,subtitle:this.title(row),fields:action.fields,method:action.method,path,fixed,mode:action.mode},row);return;}
    if(action.danger){this.detail.set(null);this.confirm.set({title:action.label+' ?',description:'Cette action modifie '+this.title(row)+'.',run:async()=>{await this.executeAction(action,path,fixed,row);}});return;}
    await this.executeAction(action,path,fixed,row);
  }
  private async executeAction(action:Action,path:string,body:Record<string,unknown>,row:Row){
    this.busy.set(true);this.modalError.set('');
    try{
      const data=await this.api.request(path,action.method,action.method==='GET'?undefined:body);
      if(action.mode==='quiz'){
        this.detail.set(null);this.answers={};this.quizResult.set(null);
        this.quiz.set({title:this.title(row),tentativeId:data.tentativeId,evaluationId:data.evaluationId,questions:data.questions||[]});
      }else if(action.method==='GET'||action.mode==='result'){
        this.detail.set(null);this.result.set({title:action.label,data});
      }else {this.detail.set(null);this.notify(action.label+' : succès.');await this.load();}
    }catch(error){this.notify(this.message(error),'error');}
    finally{this.busy.set(false);}
  }
  private buildBody(modal:Modal):Record<string,unknown>{
    const data:Record<string,unknown>={...modal.fixed};
    for(const field of modal.fields){
      const value=this.form[field.key];
      if(field.type==='multiLookup'){
        const selected=Array.isArray(value)?value:[];
        if(field.required&&!selected.length)throw new Error(field.label+' est obligatoire.');
        data[field.key]=selected;continue;
      }
      if(value===undefined||value===null||value===''){
        if(field.type==='csv'&&!field.required){data[field.key]=[];continue;}
        if(field.required)throw new Error(field.label+' est obligatoire.');
        continue;
      }
      if(field.type==='number'){
        const n=Number(value);if(!Number.isFinite(n))throw new Error(field.label+' doit être un nombre.');data[field.key]=n;
      }else if(field.type==='options'){
        const opts=Object.fromEntries(Object.entries(value||{}).map(([k,v])=>[k,String(v??'').trim()]).filter(([,v])=>!!v));
        if(Object.keys(opts).length<2)throw new Error('Saisissez au moins deux choix de réponse.');
        if(!opts[String(this.form['bonneReponse'])])throw new Error('La bonne réponse doit correspondre à un choix renseigné.');
        data[field.key]=opts;
      }else if(field.type==='json'){
        try{data[field.key]=typeof value==='string'?JSON.parse(value):value;}catch{throw new Error(field.label+' : JSON invalide.');}
      }else if(field.type==='csv'){data[field.key]=String(value).split(',').map(x=>x.trim()).filter(Boolean);}
      else if(field.type==='checkbox')data[field.key]=!!value;
      else if(field.type==='lookup'&&['competitionId','defiId'].includes(field.key))data[field.key]=Number(value);
      else if(field.type==='source')data[field.key]=String(value); else data[field.key]=value;
    }
    if (/\/(?:replanifier|planifier)$/.test(modal.path) && data['debut'] && data['fin']) return {plages:[{debut:data['debut'],fin:data['fin']}]};
    return data;
  }
  async submit(){
    const m=this.modal();if(!m||this.busy())return;
    this.modalError.set('');this.busy.set(true);
    try{
      const body=this.buildBody(m); const data=m.method==="GET"?await this.api.request(m.path+"/"+encodeURIComponent(String(body["code"]??""))):await this.api.request(m.path,m.method,body);this.modal.set(null);
      if(m.mode==='result'){this.result.set({title:m.title,data});}
      else{this.notify(m.title+' : succès.');await this.load();}
    }catch(error){this.modalError.set(this.message(error));}
    finally{this.busy.set(false);}
  }
  async confirmAction(){const c=this.confirm();if(!c||this.busy())return;this.busy.set(true);try{await c.run();this.confirm.set(null);}catch(error){this.notify(this.message(error),'error');}finally{this.busy.set(false);}}
  options(question:Row):[string,string][]{
    let opt=question['options'];if(typeof opt==='string'){try{opt=JSON.parse(opt);}catch{opt={A:opt};}}
    if(Array.isArray(opt))return opt.map((v,i)=>[String(i),String(v)]);
    return this.objectEntries(opt).map(([key,value])=>[this.publicText(key),this.publicText(value)]);
  }
  selectAnswer(id:string,answer:string){this.answers={...this.answers,[id]:answer};}
  async sendQuiz(){
    const q=this.quiz();if(!q||this.busy())return;
    this.busy.set(true);this.modalError.set('');
    try{
      await this.api.request('tentatives/'+q.tentativeId+'/soumettre','POST',{evaluationId:q.evaluationId,userId:this.auth.subject(),reponses:this.answers});
      const data=await this.api.request('tentatives/'+q.tentativeId+'/corriger','POST',{});
      this.quizResult.set(data);this.notify('Évaluation corrigée.');await this.load();
    }catch(error){this.modalError.set(this.message(error));}
    finally{this.busy.set(false);}
  }
  async verifyCode(){
    const m:Modal={title:'Vérifier un certificat',subtitle:'Vérification de l’authenticité',fields:[{key:'code',label:'Code du certificat',required:true}],method:'GET',path:'certificats/verifier',fixed:{},mode:'result'};
    this.openModal(m);
  }
}







