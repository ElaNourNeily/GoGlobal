<?php
namespace App\Services;

use App\Services\DomainStore;
use Illuminate\Support\Str;
use Illuminate\Support\Carbon;
use InvalidArgumentException;

class WorkshopEventConsumer
{
    public function accept(array $event): bool
    {
        if (($event['version']??0)!==1 || !Str::isUuid((string)($event['eventId']??'')) || !Str::isUuid((string)($event['atelierId']??''))
            || !is_array($event['participantIds']??null) || !is_string($event['completedAt']??null)) throw new InvalidArgumentException('Invalid workshop event');
        foreach($event['participantIds'] as $user) if(!is_string($user)||!Str::isUuid($user))throw new InvalidArgumentException('Invalid participant');
        try{$completed=Carbon::parse($event['completedAt'])->utc();}catch(\Throwable $e){throw new InvalidArgumentException('Invalid workshop date');}
        return DomainStore::transaction(function()use($event,$completed){
            if(DomainStore::table('workshop_events')->where('event_id',$event['eventId'])->exists())return false;
            DomainStore::table('workshop_events')->insert(['event_id'=>$event['eventId'],'atelier_id'=>$event['atelierId'],'completed_at'=>$completed,'received_at'=>now()]);
            foreach(array_unique($event['participantIds']) as $user)DomainStore::table('workshop_attendees')->updateOrInsert(['atelier_id'=>$event['atelierId'],'user_id'=>$user],['completed_at'=>$completed]);
            return true;
        });
    }
}
