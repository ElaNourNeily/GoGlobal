<?php
namespace Tests\Feature;

use App\Services\FeedbackAnalysis;
use App\Services\WorkshopEventConsumer;
use Firebase\JWT\JWT;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Support\Facades\Http;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Str;
use Tests\TestCase;

class Ms6ApiTest extends TestCase
{
    use RefreshDatabase;
    private string $key;
    private ?string $mongoTestDatabase=null;
    private string $student='a500f800-60d4-4d5a-8e06-80cae131c1e1';
    private string $other='a500f800-60d4-4d5a-8e06-80cae131c1e2';
    private string $admin='a500f800-60d4-4d5a-8e06-80cae131c1e3';
    private string $workshop='a500f800-60d4-4d5a-8e06-80cae131c1e4';
    protected function setUp():void {
        parent::setUp();
        if(getenv('MS6_TEST_MONGO')==='1'){
            $this->mongoTestDatabase='feedback_ms6_test_'.strtolower(bin2hex(random_bytes(5)));
            config(['skillforge.storage'=>'mongodb','database.connections.mongodb.database'=>$this->mongoTestDatabase]);
            DB::purge('mongodb');
            app(\App\Services\MongoProvisioner::class)->indexes();
        }
        $options=['private_key_bits'=>2048,'private_key_type'=>OPENSSL_KEYTYPE_RSA];
        $config=dirname(PHP_BINARY).DIRECTORY_SEPARATOR.'extras'.DIRECTORY_SEPARATOR.'ssl'.DIRECTORY_SEPARATOR.'openssl.cnf';
        if(is_file($config))$options['config']=$config;
        $private=openssl_pkey_new($options);
        openssl_pkey_export($private,$pem,null,$options);$this->key=$pem;
        $rsa=openssl_pkey_get_details($private)['rsa'];
        $b64=fn($s)=>rtrim(strtr(base64_encode($s),'+/','-_'),'=');
        Http::fake([
          config('skillforge.issuer').'/protocol/openid-connect/certs'=>Http::response(['keys'=>[['kid'=>'test-key','kty'=>'RSA','alg'=>'RS256','use'=>'sig','n'=>$b64($rsa['n']),'e'=>$b64($rsa['e'])]]]),
          config('skillforge.ms3').'/internal/v1/ateliers/*'=>Http::response(['id'=>$this->workshop,'statut'=>'TERMINE']),
          config('skillforge.ms3').'/api/v1/ateliers/*'=>Http::response(['id'=>$this->workshop,'titre'=>'Atelier Laravel']),
        ]);
    }
    protected function tearDown():void {
        if($this->mongoTestDatabase!==null && str_starts_with($this->mongoTestDatabase,'feedback_ms6_test_')
           && config('database.connections.mongodb.database')===$this->mongoTestDatabase){
            DB::connection('mongodb')->getDatabase()->drop();
            DB::purge('mongodb');
        }
        parent::tearDown();
    }
    private function token(string $id,array $roles=['STUDENT'],string $aud='API Gateway'):string{
        return JWT::encode(['iss'=>config('skillforge.issuer'),'aud'=>$aud,'sub'=>$id,'iat'=>time()-1,'exp'=>time()+600,'name'=>'Profil de test','realm_access'=>['roles'=>$roles]],$this->key,'RS256','test-key');
    }
    public function test_authentication_required_and_wrong_audience_rejected():void {
        $this->getJson('/api/v1/feedbacks')->assertUnauthorized();
        $this->withToken($this->token($this->student,['STUDENT'],'wrong'))->getJson('/api/v1/feedbacks')->assertUnauthorized();
        $this->withToken($this->token($this->student))->withHeader('X-User-Id',$this->other)->getJson('/api/v1/feedbacks')->assertOk();
    }
    public function test_feedback_crud_sentiment_and_privacy():void {
        $record=$this->withToken($this->token($this->student))->postJson('/api/v1/feedbacks',['titre'=>'Atelier utile','commentaire'=>'Excellent et très clair, merci !','note'=>5])->assertCreated()->assertJsonPath('sentiment','POSITIF')->json();
        $this->assertArrayNotHasKey('owner_id',$record);$this->assertArrayNotHasKey('auteur',$record);
        $this->withToken($this->token($this->other))->getJson('/api/v1/feedbacks/'.$record['id'])->assertNotFound();
        $this->withToken($this->token($this->student))->patchJson('/api/v1/feedbacks/'.$record['id'],['titre'=>'Avis modifié','commentaire'=>'Pas utile et confus.','note'=>2])->assertOk()->assertJsonPath('sentiment','NEGATIF');
        $this->withToken($this->token($this->student))->getJson('/api/v1/feedbacks/statistiques')->assertForbidden();
        $this->withToken($this->token($this->admin,['ADMIN']))->getJson('/api/v1/feedbacks/statistiques')->assertOk()->assertJsonPath('total',1);
        $this->withToken($this->token($this->student))->deleteJson('/api/v1/feedbacks/'.$record['id'])->assertNoContent();
    }
    public function test_workshop_event_idempotency_and_feedback_access():void {
        $body=['titre'=>'Avis atelier','commentaire'=>'Atelier excellent et clair','note'=>5,'atelierId'=>$this->workshop];
        $this->withToken($this->token($this->student))->postJson('/api/v1/feedbacks',$body)->assertUnprocessable();
        $event=['eventId'=>(string)Str::uuid(),'version'=>1,'atelierId'=>$this->workshop,'completedAt'=>'2026-12-30T10:00:00','participantIds'=>[$this->student]];
        $consumer=app(WorkshopEventConsumer::class);$this->assertTrue($consumer->accept($event));$this->assertFalse($consumer->accept($event));
        $this->assertSame(1,\App\Services\DomainStore::table('workshop_attendees')->count());
        $this->withToken($this->token($this->student))->postJson('/api/v1/feedbacks',$body)->assertCreated()->assertJsonPath('atelierTitre','Atelier Laravel');
        $this->withToken($this->token($this->other))->postJson('/api/v1/feedbacks',$body)->assertUnprocessable();
    }
    public function test_complaint_priority_lifecycle_history_and_outbox():void {
        $c=$this->withToken($this->token($this->student))->postJson('/api/v1/reclamations',['titre'=>'Accès impossible','description'=>'Je suis bloqué et je ne peux plus ouvrir mon cours.','categorie'=>'TECHNIQUE'])->assertCreated()->assertJsonPath('priorite','HAUTE')->assertJsonPath('statut','OUVERTE')->json();
        $id=$c['id'];$this->assertSame(1,\App\Services\DomainStore::table('outbox_events')->count());
        $this->withToken($this->token($this->other))->getJson('/api/v1/historique-traitements/'.$id)->assertNotFound();
        $this->withToken($this->token($this->student))->patchJson('/api/v1/reclamations/'.$id.'/traitement',['statut'=>'EN_COURS'])->assertForbidden();
        $admin=$this->token($this->admin,['ADMIN']);
        $this->withToken($admin)->patchJson('/api/v1/reclamations/'.$id.'/traitement',['statut'=>'RESOLUE','message'=>'Correction'])->assertConflict();
        $this->withToken($admin)->patchJson('/api/v1/reclamations/'.$id.'/traitement',['statut'=>'EN_COURS'])->assertOk();
        $this->withToken($admin)->patchJson('/api/v1/reclamations/'.$id.'/traitement',['statut'=>'RESOLUE'])->assertUnprocessable();
        $this->withToken($admin)->patchJson('/api/v1/reclamations/'.$id.'/traitement',['statut'=>'RESOLUE','message'=>'Accès rétabli.'])->assertOk()->assertJsonPath('statut','RESOLUE');
        $this->assertSame(2,\App\Services\DomainStore::table('outbox_events')->count());
        $this->assertTrue(\App\Services\DomainStore::table('outbox_events')->where('routing_key','complaint.resolved')->exists());
        $this->withToken($this->token($this->student))->getJson('/api/v1/historique-traitements/'.$id)->assertOk()->assertJsonCount(3);
    }
    public function test_withdrawal_preserves_history_and_rejects_unrelated_user():void {
        $record=$this->withToken($this->token($this->student))->postJson('/api/v1/reclamations',['titre'=>'Suggestion','description'=>'Je propose un atelier de développement logiciel.','categorie'=>'ORGANISATION'])->assertCreated()->json();
        $id=$record['id'];
        $this->withToken($this->token($this->other))->deleteJson('/api/v1/reclamations/'.$id)->assertNotFound();
        $this->withToken($this->token($this->student))->deleteJson('/api/v1/reclamations/'.$id)->assertOk()->assertJsonPath('statut','ANNULEE');
        $this->withToken($this->token($this->student))->getJson('/api/v1/historique-traitements/'.$id)->assertOk()->assertJsonCount(2);
        $this->assertSame(1,\App\Services\DomainStore::table('complaints')->count());
    }
    public function test_explainable_analysis():void {
        $a=new FeedbackAnalysis();$this->assertSame('POSITIF',$a->sentiment('Excellent, très clair !',5));$this->assertSame('NEGATIF',$a->sentiment('not good',2));$this->assertSame('NEUTRE',$a->sentiment('Atelier terminé.',3));$this->assertSame('URGENTE',$a->priority('Urgent','Problème de sécurité','TECHNIQUE'));
    }
}
