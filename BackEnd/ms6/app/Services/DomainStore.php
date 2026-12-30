<?php
namespace App\Services;

use Illuminate\Support\Facades\DB;

/** MS6's domain datastore. SQLite remains an isolated test/fallback database. */
final class DomainStore
{
    public static function mongo(): bool { return config('skillforge.storage') === 'mongodb'; }
    public static function connection() { return DB::connection(self::mongo() ? 'mongodb' : 'sqlite'); }
    public static function table(string $name) { return self::connection()->table($name); }
    public static function transaction(callable $callback) { return self::connection()->transaction($callback); }
    public static function complaintRanks(string $status, string $priority): array
    {
        if (!self::mongo()) return [];
        return ['active_rank'=>in_array($status,['OUVERTE','EN_COURS'],true)?0:1,'priority_rank'=>array_search($priority,['URGENTE','HAUTE','NORMALE','BASSE'],true)];
    }
}
