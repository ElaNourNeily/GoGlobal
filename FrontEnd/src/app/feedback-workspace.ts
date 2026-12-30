import { CommonModule } from '@angular/common';
import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService, Row } from './api.service';
import { AuthService } from './auth.service';
import { Icon } from './icon';

type Tab='feedback'|'complaints';
type Dialog='feedback'|'complaint'|'detail'|'process';
@Component({selector:'sf-feedback-workspace',standalone:true,imports:[CommonModule,FormsModule,Icon],templateUrl:'./feedback-workspace.html',styleUrl:'./feedback-workspace.css'})
export class FeedbackWorkspace implements OnInit {
 private api=inject(ApiService);readonly auth=inject(AuthService);
 readonly admin=computed(()=>this.auth.can(['ADMIN']));
 readonly tab=signal<Tab>('feedback');readonly loading=signal(true);readonly busy=signal(false);
 readonly feedback=signal<Row[]>([]);readonly complaints=signal<Row[]>([]);readonly workshops=signal<Row[]>([]);readonly eligible=signal<string[]>([]);
 readonly error=signal('');readonly notice=signal('');readonly dialog=signal<Dialog|null>(null);readonly dialogError=signal('');
 readonly selected=signal<Row|null>(null);readonly history=signal<Row[]>([]);readonly stats=signal<Row|null>(null);
 readonly filter=signal('TOUS');readonly search=signal('');
 readonly categories=[{value:'TECHNIQUE',label:'Technique'},{value:'PEDAGOGIQUE',label:'Pédagogie'},{value:'ORGANISATION',label:'Organisation'},{value:'ACCESSIBILITE',label:'Accessibilité'},{value:'AUTRE',label:'Autre'}];
 readonly priorities=['BASSE','NORMALE','HAUTE','URGENTE'];readonly states=['OUVERTE','EN_COURS','RESOLUE','CLOTUREE','ANNULEE'];
 readonly labels:Record<string,string>={POSITIF:'Positif',NEUTRE:'Neutre',NEGATIF:'Négatif',BASSE:'Basse',NORMALE:'Normale',HAUTE:'Haute',URGENTE:'Urgente',OUVERTE:'Ouverte',EN_COURS:'En cours',RESOLUE:'Résolue',CLOTUREE:'Clôturée',ANNULEE:'Retirée',ANNULATION:'Réclamation retirée',CREATION:'Réclamation enregistrée',MODIFICATION:'Réclamation modifiée',STATUT:'Statut mis à jour',PRIORITE:'Priorité ajustée',REPONSE:'Réponse du responsable'};
 readonly availableWorkshops=computed(()=>this.dialog()==='feedback'?this.workshops().filter(w=>this.eligible().includes(String(w['id']))):this.workshops());
 readonly active=computed(()=>this.complaints().filter(c=>['OUVERTE','EN_COURS'].includes(c['statut'])).length);
 readonly resolved=computed(()=>this.complaints().filter(c=>['RESOLUE','CLOTUREE'].includes(c['statut'])).length);
 readonly urgent=computed(()=>this.complaints().filter(c=>['OUVERTE','EN_COURS'].includes(c['statut'])&&c['priorite']==='URGENTE').length);
 readonly positive=computed(()=>this.feedback().filter(f=>f['sentiment']==='POSITIF').length);
 readonly average=computed(()=>{const stat=this.stats();if(this.admin()&&stat)return Number(stat['noteMoyenne']??0);const a=this.feedback();return a.length?Math.round(a.reduce((n,f)=>n+Number(f['note']??0),0)*10/a.length)/10:0});
 readonly filteredFeedback=computed(()=>this.feedback().filter(f=>(this.filter()==='TOUS'||f['sentiment']===this.filter())&&this.matches(f)));
 readonly filteredComplaints=computed(()=>this.complaints().filter(c=>(this.filter()==='TOUS'||c['statut']===this.filter())&&this.matches(c)));
 form:Record<string,any>={}; private editingId:string|null=null;
 ngOnInit(){if(this.admin())this.tab.set('complaints');void this.load();}
 clean(value:unknown){return String(value??'').replace(/[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}|\b[0-9a-f]{64}\b/gi,'référence masquée');}
 label(value:unknown){const v=String(value??'');return this.labels[v]||this.categories.find(x=>x.value===v)?.label||'—';}
 date(value:unknown){const d=new Date(String(value||''));return Number.isNaN(d.valueOf())?'—':d.toLocaleDateString('fr-FR',{day:'numeric',month:'short',year:'numeric'});}
 message(e:unknown){const raw=e instanceof Error?e.message:'';const status=Number(/^HTTP (\d{3})/.exec(raw)?.[1]);return status===401?'Votre session a expiré. Reconnectez-vous.':status===403?'Vous n’avez pas accès à cette action.':status===404?'Cet élément n’est plus disponible.':status===409?'Cette demande est déjà en cours de traitement.':status===422||status===400?'Vérifiez les informations et les conditions de votre demande.':'Une erreur temporaire est survenue. Veuillez réessayer.';}
 matches(r:Row){const q=this.search().trim().toLowerCase();return !q||['titre','description','commentaire','reference','atelierTitre','auteur'].some(k=>this.clean(r[k]).toLowerCase().includes(q));}
 async load(){
  this.loading.set(true);this.error.set('');
  try{
   const [f,c]=await Promise.all([this.api.list('feedbacks?size=100'),this.api.list('reclamations?size=100')]);this.feedback.set(f.rows);this.complaints.set(c.rows);
   if(this.admin()){try{this.stats.set(await this.api.request('feedbacks/statistiques'));}catch{}}
   try{this.workshops.set((await this.api.list('reclamations/ateliers')).rows);}catch{}
   try{const rows=await this.api.request<Row[]>('feedbacks/ateliers');this.eligible.set(rows.map(r=>String(r['atelierId'])));}catch{}
  }catch(e){this.error.set(this.message(e));}finally{this.loading.set(false);}
 }
 changeTab(t:Tab){this.tab.set(t);this.filter.set('TOUS');this.search.set('');this.notice.set('');}
 open(kind:'feedback'|'complaint',r?:Row){this.selected.set(r||null);this.editingId=r?String(r['id']):null;this.form=kind==='feedback'?{titre:r?.['titre']||'',commentaire:r?.['commentaire']||'',note:r?.['note']||5,atelierId:r?.['atelierId']||''}:{titre:r?.['titre']||'',description:r?.['description']||'',categorie:r?.['categorie']||'TECHNIQUE',atelierId:r?.['atelierId']||''};this.dialogError.set('');this.dialog.set(kind);}
 close(){if(!this.busy())this.dialog.set(null);}
 async detail(r:Row){this.selected.set(r);this.history.set([]);this.dialogError.set('');this.dialog.set('detail');try{this.history.set(await this.api.request<Row[]>('historique-traitements/'+encodeURIComponent(String(r['id']))));}catch(e){this.dialogError.set(this.message(e));}}
 process(r:Row){this.selected.set(r);this.form={statut:r['statut'],priorite:r['priorite'],message:''};this.dialogError.set('');this.dialog.set('process');}
 nextStates(r:Row|null){const status=r?.['statut'];return status==='OUVERTE'?['OUVERTE','EN_COURS']:status==='EN_COURS'?['EN_COURS','RESOLUE']:status==='RESOLUE'?['RESOLUE','CLOTUREE']:['CLOTUREE'];}
 async withdraw(r:Row){if(!window.confirm('Retirer cette réclamation ? Elle restera dans votre historique.'))return;this.busy.set(true);try{await this.api.request('reclamations/'+encodeURIComponent(String(r['id'])),'DELETE');this.notice.set('Réclamation retirée.');await this.load();}catch(e){this.notice.set(this.message(e));}finally{this.busy.set(false);}}
 async remove(r:Row){if(!window.confirm('Supprimer cet avis ?'))return;this.busy.set(true);try{await this.api.request('feedbacks/'+encodeURIComponent(String(r['id'])),'DELETE');this.notice.set('Avis supprimé.');await this.load();}catch(e){this.notice.set(this.message(e));}finally{this.busy.set(false);}}
 async submit(){
  if(this.busy())return;const mode=this.dialog();this.dialogError.set('');this.busy.set(true);
  try{
   if(mode==='feedback'||mode==='complaint'){
    const text=String(this.form['titre']||'').trim(),bodyText=String(this.form[mode==='feedback'?'commentaire':'description']||'').trim();
    if(!text||bodyText.length<(mode==='feedback'?5:10)){this.dialogError.set('Renseignez un titre et une description suffisamment détaillée.');return;}
    const endpoint=mode==='feedback'?'feedbacks':'reclamations';const body={...this.form,titre:text,atelierId:this.form['atelierId']||null};
    await this.api.request(endpoint+(this.editingId?'/'+encodeURIComponent(this.editingId):''),this.editingId?'PATCH':'POST',body);
    this.notice.set(mode==='feedback'?'Votre avis a été enregistré.':'Votre réclamation a été enregistrée.');
   }else if(mode==='process'){
    const r=this.selected();if(!r||!this.admin())return;
    if((this.form['statut']==='RESOLUE'&&r['statut']!=='RESOLUE'||this.form['priorite']!==r['priorite'])&&!String(this.form['message']||'').trim()){this.dialogError.set('Ajoutez une réponse ou une justification.');return;}
    await this.api.request('reclamations/'+encodeURIComponent(String(r['id']))+'/traitement','PATCH',this.form);this.notice.set('Traitement enregistré.');
   }
   this.dialog.set(null);await this.load();
  }catch(e){this.dialogError.set(this.message(e));}finally{this.busy.set(false);}
 }
}
