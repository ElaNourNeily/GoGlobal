<?php
return [
    'storage' => env('MS6_STORAGE', 'sqlite'),
    'issuer' => env('KEYCLOAK_ISSUER', 'http://localhost:8080/realms/Skill-Forge'),
    'audience' => env('KEYCLOAK_AUDIENCE', 'API Gateway'),
    'ms3' => env('MS3_URL', 'http://localhost:8083'),
    'eureka' => env('EUREKA_URL', 'http://localhost:8761/eureka'),
    'service_url' => env('MS6_SERVICE_URL', 'http://127.0.0.1:8087'),
    'rabbitmq' => [
        'host' => env('RABBITMQ_HOST', '127.0.0.1'),
        'port' => (int) env('RABBITMQ_PORT', 5672),
        'user' => env('RABBITMQ_USER', 'guest'),
        'password' => env('RABBITMQ_PASSWORD', 'guest'),
        'vhost' => env('RABBITMQ_VHOST', '/'),
        'exchange' => 'skillforge.events',
        'workshops_queue' => 'skillforge.ms6.workshops.v1',
    ],
];
