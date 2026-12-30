<?php
namespace App\Http\Controllers;

use App\Services\FeedbackAnalysis;
use App\Services\WorkshopLookup;
use Illuminate\Http\Request;
use App\Services\DomainStore;
use Illuminate\Support\Str;

class FeedbackController extends Controller
{
    private function identity(Request $r): array { return $r->attributes->get('identity'); }
    private function scoped(Request $r) {
        $q = DomainStore::table('feedbacks'); $identity = $this->identity($r);
        return $identity['admin'] ? $q : $q->where('owner_id',$identity['id']);
    }
    private function view(object $f, array $identity): array {
        $data = ['id'=>$f->id,'titre'=>$f->titre,'commentaire'=>$f->commentaire,'note'=>(int)$f->note,'sentiment'=>$f->sentiment,'atelierId'=>$f->atelier_id,'atelierTitre'=>$f->atelier_title,'creeLe'=>$f->created_at,'modifieLe'=>$f->updated_at,'modifiable'=>$f->owner_id===$identity['id']];
        if ($identity['admin']) $data['auteur']=$f->owner_name;
        return $data;
    }
    private function get(Request $r,string $id): object { return $this->scoped($r)->where('id',$id)->first() ?? abort(404,'Avis introuvable.'); }
    private function data(Request $r): array {
        return $r->validate(['titre'=>'required|string|max:150','commentaire'=>'required|string|min:5|max:3000','note'=>'required|integer|min:1|max:5','atelierId'=>'nullable|uuid']);
    }
    public function index(Request $r) {
        $identity=$this->identity($r);$q=$this->scoped($r);
        if(in_array($r->query('sentiment'),['POSITIF','NEUTRE','NEGATIF'],true)) $q->where('sentiment',$r->query('sentiment'));
        $total=$q->count(); $rows=$q->orderByDesc('created_at')->limit(min(100,max(1,(int)$r->query('size',100))))->get()->map(fn($f)=>$this->view($f,$identity));
        return response()->json(['data'=>$rows,'totalCount'=>$total]);
    }
    public function store(Request $r,FeedbackAnalysis $analysis,WorkshopLookup $lookup) {
        $identity=$this->identity($r);$data=$this->data($r);$atelier=$data['atelierId']??null;
        $atelierTitle=$lookup->verify($atelier,$identity['id'],true);
        $id=(string)Str::uuid();$now=now();
        DomainStore::table('feedbacks')->insert(['id'=>$id,'owner_id'=>$identity['id'],'owner_name'=>$identity['name'],'atelier_id'=>$atelier,'atelier_title'=>$atelierTitle,'titre'=>$data['titre'],'commentaire'=>$data['commentaire'],'note'=>$data['note'],'sentiment'=>$analysis->sentiment($data['commentaire'],(int)$data['note']),'created_at'=>$now,'updated_at'=>$now]);
        return response()->json($this->view($this->get($r,$id),$identity),201);
    }
    public function show(Request $r,string $id) {return response()->json($this->view($this->get($r,$id),$this->identity($r)));}
    public function update(Request $r,string $id,FeedbackAnalysis $analysis,WorkshopLookup $lookup) {
        $identity=$this->identity($r);$old=$this->get($r,$id);abort_unless($old->owner_id===$identity['id'],403);
        $data=$this->data($r);$atelier=$data['atelierId']??null;$title=$lookup->verify($atelier,$identity['id'],true);
        DomainStore::table('feedbacks')->where('id',$id)->where('owner_id',$identity['id'])->update(['titre'=>$data['titre'],'commentaire'=>$data['commentaire'],'note'=>$data['note'],'atelier_id'=>$atelier,'atelier_title'=>$title,'sentiment'=>$analysis->sentiment($data['commentaire'],(int)$data['note']),'updated_at'=>now()]);
        return $this->show($r,$id);
    }
    public function destroy(Request $r,string $id) {
        $f=$this->get($r,$id);abort_unless($f->owner_id===$this->identity($r)['id'],403);
        DomainStore::table('feedbacks')->where('id',$id)->where('owner_id',$f->owner_id)->delete(); return response()->noContent();
    }
    public function workshops(Request $r) {
        $rows=DomainStore::table('workshop_attendees')->where('user_id',$this->identity($r)['id'])->orderByDesc('completed_at')->limit(50)->get(['atelier_id','completed_at']);
        return response()->json($rows->map(fn($x)=>['atelierId'=>$x->atelier_id,'termineLe'=>$x->completed_at]));
    }
    public function statistics(Request $r) {
        abort_unless($this->identity($r)['admin'],403);
        $q=DomainStore::table('feedbacks'); $sentiments=['POSITIF'=>0,'NEUTRE'=>0,'NEGATIF'=>0];
        foreach (array_keys($sentiments) as $sentiment) $sentiments[$sentiment]=DomainStore::table('feedbacks')->where('sentiment',$sentiment)->count();
        return response()->json(['total'=>DomainStore::table('feedbacks')->count(),'noteMoyenne'=>round((float)DomainStore::table('feedbacks')->avg('note'),1),'sentiments'=>$sentiments]);
    }
}
