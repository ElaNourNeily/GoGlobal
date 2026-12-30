<?php
namespace App\Services;

/** Small explainable French/English lexical baseline, not a trained classifier. */
class FeedbackAnalysis
{
    private function normalized(string $text): string
    {
        $text = mb_strtolower($text);
        return strtr($text, ['é'=>'e','è'=>'e','ê'=>'e','ë'=>'e','à'=>'a','â'=>'a','ä'=>'a','î'=>'i','ï'=>'i','ô'=>'o','ö'=>'o','ù'=>'u','û'=>'u','ü'=>'u','ç'=>'c','œ'=>'oe','’'=>"'"]);
    }
    public function sentiment(string $text, int $rating): string
    {
        $positive = ['excellent','excellente','excellents','excellentes','super','genial','geniale','bien','utile','utiles','clair','claire','clairs','claires','interessant','interessante','interessants','interessantes','satisfait','satisfaite','merci','parfait','apprecie','reussi','great','good','helpful','excellent','amazing','love','clear','useful'];
        $negative = ['mauvais','mauvaise','decu','decue','decevant','decevante','inutile','inutiles','confus','confuse','confuses','difficile','difficiles','probleme','problemes','panne','lent','bug','impossible','frustrant','nulle','nul','bad','poor','confusing','broken','frustrated','terrible','notworking','slow'];
        $words = preg_split('/[^a-z0-9]+/', $this->normalized($text), -1, PREG_SPLIT_NO_EMPTY);
        $score = 0; $negate = 0;
        foreach ($words as $word) {
            if (in_array($word, ['pas','jamais','non','sans','not','never','no'], true)) { $negate = 3; continue; }
            $value = in_array($word, $positive,true) ? 1 : (in_array($word,$negative,true) ? -1 : 0);
            if ($value !== 0 && $negate > 0) { $value *= -1; $negate = 0; }
            else if ($negate > 0) $negate--;
            $score += $value;
        }
        if ($score === 0) $score = $rating >= 4 ? 1 : ($rating <= 2 ? -1 : 0);
        return $score > 0 ? 'POSITIF' : ($score < 0 ? 'NEGATIF' : 'NEUTRE');
    }
    public function priority(string $title, string $description, string $category): string
    {
        $text = $this->normalized($title.' '.$description);
        if (preg_match('/\b(urgence|urgent|danger|harcelement|menace|discrimination|securite|piratage|security|harassment|threat|emergency)\b/', $text)) return 'URGENTE';
        if (preg_match('/\b(bloque|bloquee|blocage|impossible|panne|inaccessible|perdu|erreur|crash|blocked|cannot|unable|unavailable|deadline)\b/', $text) || $category === 'ACCESSIBILITE') return 'HAUTE';
        if (preg_match('/\b(suggestion|amelioration|idee|suggestion|improvement|idea)\b/', $text)) return 'BASSE';
        return 'NORMALE';
    }
}
