<?php
namespace App\Services;

use App\Services\DomainStore;
use Illuminate\Support\Facades\Http;
use Illuminate\Validation\ValidationException;

class WorkshopLookup
{
    public function options(): array
    {
        try {
            $page=Http::timeout(4)->acceptJson()->get(rtrim(config('skillforge.ms3'),'/').'/api/v1/ateliers',['size'=>100])->throw()->json();
            $rows=$page['content']??$page;
            if(!is_array($rows))return [];
            return array_values(array_map(fn($a)=>['id'=>$a['id'],'titre'=>mb_substr((string)($a['titre']??'Atelier'),0,200)],array_filter($rows,fn($a)=>is_array($a)&&isset($a['id'])&&\Illuminate\Support\Str::isUuid((string)$a['id']))));
        }catch(\Throwable $e){abort(503,'Les ateliers sont momentanément indisponibles.');}
    }
    public function verify(?string $id, string $owner, bool $completedRequired): ?string
    {
        if (!$id) return null;
        try {
            $status = Http::timeout(4)->acceptJson()->get(rtrim(config('skillforge.ms3'),'/').'/internal/v1/ateliers/'.rawurlencode($id).'/statut');
            if ($status->status() === 404) throw ValidationException::withMessages(['atelierId'=>'Atelier introuvable.']);
            $status->throw();
            $detail = Http::timeout(4)->acceptJson()->get(rtrim(config('skillforge.ms3'),'/').'/api/v1/ateliers/'.rawurlencode($id))->throw()->json();
            if ($completedRequired && !DomainStore::table('workshop_attendees')->where('atelier_id',$id)->where('user_id',$owner)->exists()) {
                throw ValidationException::withMessages(['atelierId'=>'Vous pouvez donner un avis après validation de votre présence.']);
            }
            return mb_substr((string) ($detail['titre'] ?? 'Atelier'), 0, 200);
        } catch (ValidationException $e) { throw $e; }
        catch (\Throwable $e) { abort(503,'La vérification de l’atelier est momentanément indisponible.'); }
    }
}
