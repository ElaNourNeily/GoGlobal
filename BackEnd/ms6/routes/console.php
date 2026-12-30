<?php

use Illuminate\Support\Facades\Artisan;
use App\Services\EventBridge;
use App\Services\EurekaRegistration;

Artisan::command('ms6:worker {--once : Process one batch and exit}', function () {
    $last=0;
    do {
        if(time()-$last>=25){
            if(!app(EurekaRegistration::class)->heartbeat())$this->warn('Eureka unavailable; will retry on next heartbeat.');
            else $this->info('MS6 registered with Eureka.');
            $last=time();
        }
        try{
            $counts=app(EventBridge::class)->cycle();
            if($counts['workshops']||$counts['published'])$this->info('Workshop events: '.$counts['workshops'].'; complaint events published: '.$counts['published']);
        }catch(Throwable $e){$this->warn('Event broker temporarily unavailable; pending work retained.');if($this->option('once'))return 1;}
        if($this->option('once'))return 0;
        sleep(2);
    }while(true);
})->purpose('Register MS6 and process durable RabbitMQ messages');


Artisan::command('ms6:mongo-setup {--import : Copy existing local SQLite domain data without modifying the source}', function () {
    $provisioner=app(\App\Services\MongoProvisioner::class);
    $provisioner->indexes();
    $this->info('MongoDB collections and indexes ready.');
    if($this->option('import')){
        foreach($provisioner->importSqlite() as $name=>$count)$this->line($name.': '.$count['verified'].' verified, '.$count['inserted'].' newly copied');
    }
})->purpose('Provision MongoDB and optionally import the local demo records');

Artisan::command('ms6:mongo-status', function () {
    try{
        $db=\Illuminate\Support\Facades\DB::connection('mongodb')->getDatabase();
        $hello=$db->command(['hello'=>1])->toArray()[0];
        if(!($hello->isWritablePrimary??false)||!isset($hello->setName)){ $this->error('MongoDB replica primary is not ready.');return 1; }
        $this->info('MongoDB ready: '.$hello->setName);return 0;
    }catch(Throwable $e){$this->error('MongoDB not ready.');return 1;}
})->purpose('Check the private MongoDB replica primary');
