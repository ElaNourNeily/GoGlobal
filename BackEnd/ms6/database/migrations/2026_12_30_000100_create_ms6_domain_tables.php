<?php
use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration {
    public function up(): void
    {
        Schema::create('feedbacks', function (Blueprint $t) {
            $t->uuid('id')->primary(); $t->uuid('owner_id')->index(); $t->string('owner_name',120);
            $t->uuid('atelier_id')->nullable(); $t->string('atelier_title',200)->nullable();
            $t->string('titre',150); $t->text('commentaire'); $t->unsignedTinyInteger('note');
            $t->string('sentiment',12); $t->timestamps();
            $t->index(['owner_id','created_at']);
        });
        Schema::create('complaints', function (Blueprint $t) {
            $t->uuid('id')->primary(); $t->string('reference',30)->unique(); $t->uuid('owner_id')->index(); $t->string('owner_name',120);
            $t->uuid('atelier_id')->nullable(); $t->string('atelier_title',200)->nullable(); $t->string('categorie',25);
            $t->string('titre',150); $t->text('description'); $t->string('priorite',12); $t->string('statut',20)->index(); $t->timestamp('resolved_at')->nullable(); $t->timestamps();
            $t->index(['owner_id','created_at']);
        });
        Schema::create('complaint_histories', function (Blueprint $t) {
            $t->id(); $t->foreignUuid('complaint_id')->constrained('complaints')->cascadeOnDelete();
            $t->string('action',40); $t->string('statut',20); $t->text('message')->nullable(); $t->timestamp('created_at');
        });
        Schema::create('workshop_events', function (Blueprint $t) {
            $t->uuid('event_id')->primary(); $t->uuid('atelier_id')->index(); $t->timestamp('completed_at'); $t->timestamp('received_at');
        });
        Schema::create('workshop_attendees', function (Blueprint $t) {
            $t->uuid('atelier_id'); $t->uuid('user_id'); $t->timestamp('completed_at');
            $t->primary(['atelier_id','user_id']); $t->index('user_id');
        });
        Schema::create('outbox_events', function (Blueprint $t) {
            $t->uuid('id')->primary(); $t->string('routing_key',80); $t->json('payload'); $t->timestamp('created_at'); $t->timestamp('published_at')->nullable()->index();
        });
    }
    public function down(): void
    {
        foreach (['outbox_events','workshop_attendees','workshop_events','complaint_histories','complaints','feedbacks'] as $table) Schema::dropIfExists($table);
    }
};
