<?php
use Illuminate\Support\Facades\Route;
use App\Http\Controllers\FeedbackController;
use App\Http\Controllers\ComplaintController;

Route::prefix('v1')->middleware('keycloak')->group(function () {
    Route::get('/feedbacks', [FeedbackController::class,'index']);
    Route::post('/feedbacks', [FeedbackController::class,'store']);
    Route::get('/feedbacks/ateliers', [FeedbackController::class,'workshops']);
    Route::get('/feedbacks/statistiques', [FeedbackController::class,'statistics']);
    Route::get('/feedbacks/{id}', [FeedbackController::class,'show'])->whereUuid('id');
    Route::patch('/feedbacks/{id}', [FeedbackController::class,'update'])->whereUuid('id');
    Route::delete('/feedbacks/{id}', [FeedbackController::class,'destroy'])->whereUuid('id');
    Route::get('/reclamations/ateliers', [ComplaintController::class,'workshops']);
    Route::get('/reclamations', [ComplaintController::class,'index']);
    Route::post('/reclamations', [ComplaintController::class,'store']);
    Route::get('/reclamations/{id}', [ComplaintController::class,'show'])->whereUuid('id');
    Route::patch('/reclamations/{id}', [ComplaintController::class,'update'])->whereUuid('id');
    Route::delete('/reclamations/{id}', [ComplaintController::class,'withdraw'])->whereUuid('id');
    Route::patch('/reclamations/{id}/traitement', [ComplaintController::class,'process'])->whereUuid('id');
    Route::get('/historique-traitements/{id}', [ComplaintController::class,'history'])->whereUuid('id');
});
