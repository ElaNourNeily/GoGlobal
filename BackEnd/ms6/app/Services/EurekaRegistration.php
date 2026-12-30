<?php
namespace App\Services;

use Illuminate\Support\Facades\Http;

class EurekaRegistration
{
    private const APP='MS-FEEDBACK-RECLAMATIONS';
    public function heartbeat(): bool
    {
        $url=rtrim(config('skillforge.service_url'),'/');$parts=parse_url($url);$host=$parts['host']??'127.0.0.1';$port=$parts['port']??8087;
        $instance='skillforge-ms6:'.$port;
        $registry=rtrim(config('skillforge.eureka'),'/').'/apps/'.self::APP;
        try{
            if(!Http::timeout(2)->get($url.'/up')->successful())return false;
            $heartbeat=Http::timeout(3)->put($registry.'/'.rawurlencode($instance));
            if($heartbeat->successful())return true;
            $payload=['instance'=>['instanceId'=>$instance,'app'=>self::APP,'hostName'=>$host,'ipAddr'=>$host,'status'=>'UP','overriddenstatus'=>'UNKNOWN','port'=>['$'=>$port,'@enabled'=>'true'],'securePort'=>['$'=>443,'@enabled'=>'false'],'homePageUrl'=>$url.'/','statusPageUrl'=>$url.'/up','healthCheckUrl'=>$url.'/up','vipAddress'=>'ms-feedback-reclamations','secureVipAddress'=>'ms-feedback-reclamations','dataCenterInfo'=>['@class'=>'com.netflix.appinfo.InstanceInfo$DefaultDataCenterInfo','name'=>'MyOwn'],'leaseInfo'=>['renewalIntervalInSecs'=>30,'durationInSecs'=>90],'metadata'=>['language'=>'php']]];
            return Http::timeout(5)->asJson()->post($registry,$payload)->successful();
        }catch(\Throwable $e){return false;}
    }
}
