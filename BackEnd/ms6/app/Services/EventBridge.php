<?php
namespace App\Services;

use App\Services\DomainStore;
use PhpAmqpLib\Connection\AMQPStreamConnection;
use PhpAmqpLib\Message\AMQPMessage;
use PhpAmqpLib\Channel\AMQPChannel;

class EventBridge
{
    public function cycle(): array
    {
        $c=config('skillforge.rabbitmq');
        $connection=new AMQPStreamConnection($c['host'],$c['port'],$c['user'],$c['password'],$c['vhost'],false,'AMQPLAIN',null,'en_US',3.0,5.0,null,false,0);
        $channel=$connection->channel();
        try {
            $channel->exchange_declare($c['exchange'],'topic',false,true,false);
            $channel->queue_declare($c['workshops_queue'],false,true,false,false);
            $channel->queue_bind($c['workshops_queue'],$c['exchange'],'workshop.completed');
            $processed=0;
            for($i=0;$i<50;$i++){
                $message=$channel->basic_get($c['workshops_queue'],false);
                if(!$message)break;
                try {
                    $event=json_decode($message->getBody(),true,512,JSON_THROW_ON_ERROR);
                    if(!is_array($event))throw new \InvalidArgumentException('Invalid payload');
                    if(app(WorkshopEventConsumer::class)->accept($event))$processed++;
                    $message->ack();
                } catch(\JsonException|\InvalidArgumentException $e){$message->reject(false);}
                catch(\Throwable $e){$message->reject(true);throw $e;}
            }
            $channel->confirm_select();$nack=false;
            $channel->set_nack_handler(function()use(&$nack){$nack=true;});
            $published=0;
            foreach(DomainStore::table('outbox_events')->whereNull('published_at')->orderBy('created_at')->limit(50)->get() as $event){
                $nack=false;
                $channel->basic_publish(new AMQPMessage($event->payload,['content_type'=>'application/json','delivery_mode'=>2,'message_id'=>$event->id]),$c['exchange'],$event->routing_key);
                $channel->wait_for_pending_acks(5);
                if($nack)break;
                DomainStore::table('outbox_events')->where('id',$event->id)->whereNull('published_at')->update(['published_at'=>now()]);$published++;
            }
            return ['workshops'=>$processed,'published'=>$published];
        }finally{
            try{$channel->close();}catch(\Throwable $e){}
            try{$connection->close();}catch(\Throwable $e){}
        }
    }
}
