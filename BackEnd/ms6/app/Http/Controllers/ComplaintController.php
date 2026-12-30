<?php
namespace App\Http\Controllers;

use App\Services\FeedbackAnalysis;
use App\Services\WorkshopLookup;
use Illuminate\Http\Request;
use App\Services\DomainStore;
use Illuminate\Support\Str;

class ComplaintController extends Controller
{
    private const CATEGORIES=['TECHNIQUE','PEDAGOGIQUE','ORGANISATION','ACCESSIBILITE','AUTRE'];
    private const PRIORITIES=['BASSE','NORMALE','HAUTE','URGENTE'];
    private const STATES=['OUVERTE','EN_COURS','RESOLUE','CLOTUREE','ANNULEE'];
    private function identity(Request $r): array { return $r->attributes->get('identity'); }
    private function scoped(Request $r) { $q=DomainStore::table('complaints');$who=$this->identity($r);return $who['admin']?$q:$q->where('owner_id',$who['id']);}
    private function get(Request $r,string $id): object {return $this->scoped($r)->where('id',$id)->first()??abort(404,'Réclamation introuvable.');}
    private function view(object $c,array $who): array {
        $data=['id'=>$c->id,'reference'=>$c->reference,'titre'=>$c->titre,'description'=>$c->description,'categorie'=>$c->categorie,'priorite'=>$c->priorite,'statut'=>$c->statut,'atelierId'=>$c->atelier_id,'atelierTitre'=>$c->atelier_title,'creeLe'=>$c->created_at,'modifieLe'=>$c->updated_at,'resoluLe'=>$c->resolved_at,'modifiable'=>$c->owner_id===$who['id']&&$c->statut==='OUVERTE'];
        if($who['admin'])$data['auteur']=$c->owner_name;return $data;
    }
    private function data(Request $r): array {
        return $r->validate(['titre'=>'required|string|max:150','description'=>'required|string|min:10|max:4000','categorie'=>'required|in:'.implode(',',self::CATEGORIES),'atelierId'=>'nullable|uuid']);
    }
    private function log(string $id,string $action,string $status,?string $message=null): void {
        DomainStore::table('complaint_histories')->insert(['complaint_id'=>$id,'action'=>$action,'statut'=>$status,'message'=>$message,'created_at'=>now()]);
    }
    private function event(string $type,object $c): void {
        $id=(string)Str::uuid();$now=now();$routing=$type==='ComplaintCreated'?'complaint.created':'complaint.resolved';
        DomainStore::table('outbox_events')->insert(['id'=>$id,'routing_key'=>$routing,'payload'=>json_encode(['eventId'=>$id,'version'=>1,'eventType'=>$type,'complaintId'=>$c->id,'priority'=>$c->priorite,'status'=>$c->statut,'atelierId'=>$c->atelier_id,'occurredAt'=>$now->toIso8601String()],JSON_THROW_ON_ERROR),'created_at'=>$now,'published_at'=>null]);
    }
    public function workshops(WorkshopLookup $lookup) { return response()->json($lookup->options()); }
    public function index(Request $r) {
        $who=$this->identity($r);$q=$this->scoped($r);
        if(in_array($r->query('statut'),self::STATES,true))$q->where('statut',$r->query('statut'));
        if(in_array($r->query('priorite'),self::PRIORITIES,true))$q->where('priorite',$r->query('priorite'));
        $total=$q->count();if($who['admin']){if(DomainStore::mongo())$q->orderBy('active_rank')->orderBy('priority_rank');else $q->orderByRaw("CASE WHEN statut IN ('OUVERTE','EN_COURS') THEN 0 ELSE 1 END")->orderByRaw("CASE priorite WHEN 'URGENTE' THEN 0 WHEN 'HAUTE' THEN 1 WHEN 'NORMALE' THEN 2 ELSE 3 END");}
        $data=$q->orderByDesc('created_at')->limit(min(100,max(1,(int)$r->query('size',100))))->get()->map(fn($c)=>$this->view($c,$who));
        return response()->json(['data'=>$data,'totalCount'=>$total]);
    }
    public function store(Request $r,FeedbackAnalysis $analysis,WorkshopLookup $lookup) {
        $who=$this->identity($r);$d=$this->data($r);$atelier=$d['atelierId']??null;$title=$lookup->verify($atelier,$who['id'],false);
        $id=(string)Str::uuid();$ref='REC-'.date('ymd').'-'.strtoupper(bin2hex(random_bytes(4)));$now=now();
        DomainStore::transaction(function() use($id,$ref,$who,$d,$atelier,$title,$now,$analysis){
            DomainStore::table('complaints')->insert(['id'=>$id,'reference'=>$ref,'owner_id'=>$who['id'],'owner_name'=>$who['name'],'categorie'=>$d['categorie'],'atelier_id'=>$atelier,'atelier_title'=>$title,'titre'=>$d['titre'],'description'=>$d['description'],'priorite'=>$analysis->priority($d['titre'],$d['description'],$d['categorie']),'statut'=>'OUVERTE','resolved_at'=>null,'created_at'=>$now,'updated_at'=>$now]+DomainStore::complaintRanks('OUVERTE',$analysis->priority($d['titre'],$d['description'],$d['categorie'])));
            $this->log($id,'CREATION','OUVERTE','Votre réclamation a été enregistrée.');
            $this->event('ComplaintCreated',DomainStore::table('complaints')->where('id',$id)->first());
        });
        return response()->json($this->view($this->get($r,$id),$who),201);
    }
    public function show(Request $r,string $id){return response()->json($this->view($this->get($r,$id),$this->identity($r)));}
    public function update(Request $r,string $id,FeedbackAnalysis $analysis,WorkshopLookup $lookup){
        $who=$this->identity($r);$c=$this->get($r,$id);abort_unless($c->owner_id===$who['id'],403);abort_unless($c->statut==='OUVERTE',409,'La réclamation est déjà en cours de traitement.');
        $d=$this->data($r);$atelier=$d['atelierId']??null;$title=$lookup->verify($atelier,$who['id'],false);
        DomainStore::transaction(function()use($id,$d,$atelier,$title,$analysis,$who){
            $changed=DomainStore::table('complaints')->where('id',$id)->where('owner_id',$who['id'])->where('statut','OUVERTE')->update(['titre'=>$d['titre'],'description'=>$d['description'],'categorie'=>$d['categorie'],'atelier_id'=>$atelier,'atelier_title'=>$title,'priorite'=>$analysis->priority($d['titre'],$d['description'],$d['categorie']),'updated_at'=>now()]+DomainStore::complaintRanks('OUVERTE',$analysis->priority($d['titre'],$d['description'],$d['categorie'])));
            abort_unless($changed,409,'Cette réclamation a été mise à jour.');
            $this->log($id,'MODIFICATION','OUVERTE','La réclamation a été modifiée.');
        });
        return $this->show($r,$id);
    }
    public function withdraw(Request $r,string $id){
        $who=$this->identity($r);$c=$this->get($r,$id);abort_unless($c->owner_id===$who['id'],403);
        DomainStore::transaction(function()use($id,$who){
            $updated=DomainStore::table('complaints')->where('id',$id)->where('owner_id',$who['id'])->where('statut','OUVERTE')->update(['statut'=>'ANNULEE','updated_at'=>now()]+(DomainStore::mongo()?['active_rank'=>1]:[]));
            abort_unless($updated,409,'Seule une demande ouverte peut être retirée.');
            $this->log($id,'ANNULATION','ANNULEE','Vous avez retiré votre réclamation.');
        });
        return $this->show($r,$id);
    }
    public function process(Request $r,string $id){
        $who=$this->identity($r);abort_unless($who['admin'],403,'Accès réservé aux responsables.');
        $d=$r->validate(['statut'=>'required|in:'.implode(',',self::STATES),'priorite'=>'nullable|in:'.implode(',',self::PRIORITIES),'message'=>'nullable|string|max:2000']);
        DomainStore::transaction(function()use($r,$id,$d){
            $query=DomainStore::table('complaints')->where('id',$id);if(!DomainStore::mongo())$query->lockForUpdate();$c=$query->first()??abort(404,'Réclamation introuvable.');
            $next=$d['statut'];$priority=$d['priorite']??$c->priorite;$msg=trim((string)($d['message']??''));
            $allowed=['OUVERTE'=>['OUVERTE','EN_COURS'],'EN_COURS'=>['EN_COURS','RESOLUE'],'RESOLUE'=>['RESOLUE','CLOTUREE'],'CLOTUREE'=>['CLOTUREE'],'ANNULEE'=>['ANNULEE']];
            abort_unless(in_array($next,$allowed[$c->statut],true),409,'Transition de statut non autorisée.');
            abort_if(in_array($c->statut,['CLOTUREE','ANNULEE'],true),409,'Cette réclamation est clôturée.');
            abort_if($next==='RESOLUE'&&$c->statut!=='RESOLUE'&&$msg==='',422,'Ajoutez une réponse avant de résoudre la réclamation.');
            abort_if($priority!==$c->priorite&&$msg==='',422,'Justifiez le changement de priorité.');
            abort_if($next===$c->statut&&$priority===$c->priorite&&$msg==='',422,'Aucun changement à enregistrer.');
            $resolved=$next==='RESOLUE'&&$c->statut!=='RESOLUE';
            $updated=DomainStore::table('complaints')->where('id',$id)->where('statut',$c->statut)->where('priorite',$c->priorite)->update(['statut'=>$next,'priorite'=>$priority,'resolved_at'=>$resolved?now():($c->resolved_at??null),'updated_at'=>now()]+DomainStore::complaintRanks($next,$priority));abort_unless($updated||($next===$c->statut&&$priority===$c->priorite),409,'La réclamation a été modifiée entre-temps.');
            $this->log($id,$next!==$c->statut?'STATUT':($priority!==$c->priorite?'PRIORITE':'REPONSE'),$next,$msg!==''?$msg:($next==='EN_COURS'?'Votre réclamation est en cours de traitement.':'Statut mis à jour.'));
            if($resolved)$this->event('ComplaintResolved',DomainStore::table('complaints')->where('id',$id)->first());
        });
        return $this->show($r,$id);
    }
    public function history(Request $r,string $id){
        $this->get($r,$id);
        return response()->json(DomainStore::table('complaint_histories')->where('complaint_id',$id)->oldest('created_at')->oldest('id')->get()->map(fn($h)=>['action'=>$h->action,'statut'=>$h->statut,'message'=>$h->message,'date'=>$h->created_at]));
    }
}
