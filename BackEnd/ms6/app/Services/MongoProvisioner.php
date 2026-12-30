<?php
namespace App\Services;

use Illuminate\Support\Facades\DB;
use Illuminate\Support\Carbon;
use MongoDB\BSON\UTCDateTime;

final class MongoProvisioner
{
    public function indexes(): void
    {
        $db=DB::connection('mongodb')->getDatabase();
        $db->selectCollection('feedbacks')->createIndexes([
            ['key'=>['owner_id'=>1,'created_at'=>-1]],
            ['key'=>['sentiment'=>1]],
        ]);
        $db->selectCollection('complaints')->createIndexes([
            ['key'=>['reference'=>1],'unique'=>true],
            ['key'=>['owner_id'=>1,'created_at'=>-1]],
            ['key'=>['active_rank'=>1,'priority_rank'=>1,'created_at'=>-1]],
        ]);
        $db->selectCollection('complaint_histories')->createIndex(['complaint_id'=>1,'created_at'=>1,'_id'=>1]);
        $db->selectCollection('workshop_events')->createIndex(['event_id'=>1],['unique'=>true]);
        $db->selectCollection('workshop_attendees')->createIndexes([
            ['key'=>['atelier_id'=>1,'user_id'=>1],'unique'=>true],
            ['key'=>['user_id'=>1,'completed_at'=>-1]],
        ]);
        $db->selectCollection('outbox_events')->createIndex(['published_at'=>1,'created_at'=>1]);
    }
    public function importSqlite(): array
    {
        $this->indexes();
        $db=DB::connection('mongodb')->getDatabase();
        $sqlite=DB::connection('sqlite');$counts=[];
        foreach(['feedbacks','complaints','complaint_histories','workshop_events','workshop_attendees','outbox_events'] as $name){
            $collection=$db->selectCollection($name);$total=0;$inserted=0;
            foreach($sqlite->table($name)->get() as $row){
                $doc=(array)$row;
                if(array_key_exists('id',$doc)){
                    $doc['_id']=$doc['id'];unset($doc['id']);$filter=['_id'=>$doc['_id']];
                }elseif($name==='workshop_events')$filter=['event_id'=>$doc['event_id']];
                else $filter=['atelier_id'=>$doc['atelier_id'],'user_id'=>$doc['user_id']];
                foreach(['created_at','updated_at','resolved_at','published_at','completed_at','received_at'] as $field)if(isset($doc[$field]))$doc[$field]=new UTCDateTime(Carbon::parse($doc[$field],'UTC'));
                if($name==='complaints'){
                    $doc['active_rank']=in_array($doc['statut'],['OUVERTE','EN_COURS'],true)?0:1;
                    $doc['priority_rank']=array_search($doc['priorite'],['URGENTE','HAUTE','NORMALE','BASSE'],true);
                }
                // Preserve any document already imported or updated in MongoDB.
                $result=$collection->updateOne($filter,['$setOnInsert'=>$doc],['upsert'=>true]);
                $inserted+=$result->getUpsertedCount();
                if(!$collection->findOne($filter))throw new \RuntimeException('A migrated document could not be verified.');
                $total++;
            }
            $counts[$name]=['source'=>$total,'inserted'=>$inserted,'verified'=>$total];
        }
        return $counts;
    }
}
