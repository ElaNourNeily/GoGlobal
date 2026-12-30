<?php
namespace App\Http\Middleware;

use Closure;
use Firebase\JWT\JWK;
use Firebase\JWT\JWT;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\Cache;
use Illuminate\Support\Facades\Http;
use Illuminate\Support\Str;
use Symfony\Component\HttpFoundation\Response;

class KeycloakToken
{
    public function handle(Request $request, Closure $next): Response
    {
        $token = $request->bearerToken();
        if (!$token || strlen($token) > 16000) return response()->json(['message' => 'Authentification requise.'], 401);
        $issuer = rtrim(config('skillforge.issuer'), '/');
        $cacheKey = 'ms6.jwks.'.hash('sha256', $issuer);
        try {
            $jwks = Cache::remember($cacheKey, 600, fn () => Http::timeout(4)->acceptJson()->get($issuer.'/protocol/openid-connect/certs')->throw()->json());
            try { $claims = JWT::decode($token, JWK::parseKeySet($jwks, 'RS256')); }
            catch (\UnexpectedValueException $exception) {
                // Retry once only for unknown key IDs (rotation).
                if (!str_contains($exception->getMessage(), 'kid')) throw $exception;
                Cache::forget($cacheKey);
                $jwks = Cache::remember($cacheKey, 600, fn () => Http::timeout(4)->acceptJson()->get($issuer.'/protocol/openid-connect/certs')->throw()->json());
                $claims = JWT::decode($token, JWK::parseKeySet($jwks, 'RS256'));
            }
            if (($claims->iss ?? '') !== $issuer || !in_array(config('skillforge.audience'), (array) ($claims->aud ?? []), true)
                || !isset($claims->exp) || $claims->exp <= time() || !Str::isUuid((string) ($claims->sub ?? ''))) {
                return response()->json(['message' => 'Session non valide.'], 401);
            }
        } catch (\Illuminate\Http\Client\ConnectionException|\Illuminate\Http\Client\RequestException $e) {
            return response()->json(['message' => 'Authentification temporairement indisponible.'], 503);
        } catch (\Throwable $e) {
            return response()->json(['message' => 'Session non valide.'], 401);
        }
        $audience = config('skillforge.audience');
        $roles = array_values(array_unique(array_merge((array) ($claims->realm_access->roles ?? []), (array) ($claims->resource_access->{$audience}->roles ?? []))));
        $request->attributes->set('identity', ['id' => $claims->sub, 'name' => mb_substr((string) ($claims->name ?? $claims->preferred_username ?? 'Membre'), 0, 120), 'admin' => in_array('ADMIN', $roles, true)]);
        return $next($request);
    }
}
