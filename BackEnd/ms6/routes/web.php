<?php
use Illuminate\Support\Facades\Route;
Route::get('/',fn()=>response()->json(['service'=>'SkillForge Assistance','status'=>'available']));
