export type Method = 'GET' | 'POST' | 'PATCH' | 'PUT' | 'DELETE';
export type FieldType = 'text' | 'number' | 'textarea' | 'select' | 'datetime-local' | 'lookup' | 'json' | 'csv' | 'checkbox' | 'multiLookup' | 'hidden' | 'source' | 'options';
export interface Field {
  key: string; label: string; type?: FieldType; required?: boolean; options?: string[];
  lookup?: string; lookupValue?: string; initial?: string | number | boolean; hint?: string;
}
export interface Column { key: string; label: string; kind?: 'status' | 'date' | 'boolean' | 'id' | 'number'; }
export interface Action {
  label: string; url: string; method: Method; roles?: string[];
  fields?: Field[]; fixed?: Record<string, unknown>; mode?: 'quiz' | 'result'; danger?: boolean;
  when?: string[]; idField?: string;
}
export interface Resource {
  id: string; group: string; title: string; singular: string; intro: string; path: string; columns: Column[];
  fields?: Field[]; createRoles?: string[]; editRoles?: string[]; deleteRoles?: string[]; viewRoles?: string[];
  edit?: boolean; remove?: boolean; actions?: Action[]; noList?: boolean; listPath?: string;
}
export interface Group { id: string; label: string; short: string; code: string; description: string; icon: string; accent: string; defaultResource: string; }
export const groups: Group[] = [
  {id:'catalogue',label:'Catalogue',short:'Formations',code:'MS1',description:'Apprendre et structurer les connaissances',icon:'book',accent:'blue',defaultResource:'formations'},
  {id:'competitions',label:'Compétitions',short:'Compétitions',code:'MS2',description:'Participer aux défis et suivre les classements',icon:'trophy',accent:'amber',defaultResource:'competitions'},
  {id:'ateliers',label:'Ateliers',short:'Ateliers',code:'MS3',description:'Réserver et organiser la pratique',icon:'calendar',accent:'teal',defaultResource:'ateliers'},
  {id:'evaluations',label:'Évaluations',short:'Évaluations',code:'MS4',description:'Mesurer et valider les compétences',icon:'clipboard',accent:'violet',defaultResource:'evaluations'},
  {id:'portfolio',label:'Portfolio',short:'Portfolios',code:'MS5',description:'Valoriser les acquis et les certificats',icon:'award',accent:'rose',defaultResource:'portfolios'},
  {id:'assistance',label:'Assistance',short:'Avis',code:'MS6',description:'Partager votre expérience et suivre vos demandes',icon:'message',accent:'teal',defaultResource:'feedbacks'},
];
const teacher = ['TEACHER']; const organizer = ['ORGANIZER']; const workshop = ['WORKSHOP_MANAGER']; const certifier = ['CERTIFIER'];
const all: string[] = [];
const f=(key:string,label:string,type:FieldType='text',required=true,extra:Partial<Field>={}):Field=>({key,label,type,required,...extra});
const c=(key:string,label:string,kind?:Column['kind']):Column=>({key,label,kind});
const a=(label:string,url:string,method:Method='GET',roles?:string[],fields?:Field[],extra:Partial<Action>={}):Action=>({label,url,method,roles,fields,...extra});
const formationFields = [
  f('titre','Titre'), f('description','Description','textarea',false),
  f('niveau','Niveau','select',false,{options:['DEBUTANT','INTERMEDIAIRE','AVANCE'],initial:'DEBUTANT'}),
  f('categorie','Catégorie','text',false), f('dureeEstimeeHeures','Durée estimée (h)','number',false,{initial:1}),
];
const competitionFields = [
  f('titre','Titre'),f('description','Description','textarea',false),
  f('format','Format','select',true,{options:['INDIVIDUEL','EQUIPE'],initial:'INDIVIDUEL'}),
  f('dateDebut','Date de début','datetime-local'),f('dateFin','Date de fin','datetime-local'),
  f('capaciteMax','Capacité maximale','number',true,{initial:30}),f('penaliteParHeure','Pénalité par heure','number',false,{initial:0}),
];
const defiFields = [
  f('titre','Titre'),f('description','Description','textarea',false),f('competitionId','Compétition','lookup',true,{lookup:'competitions'}),
  f('evaluationRef','Évaluation associée (facultatif)','lookup',false,{lookup:'evaluations'}),
  f('pointsMax','Points maximum','number',true,{initial:100}),f('difficulte','Difficulté','select',true,{options:['FACILE','MOYEN','DIFFICILE','EXPERT'],initial:'MOYEN'}),
  f('dateDebut','Début','datetime-local'),f('dateLimite','Date limite','datetime-local'),
];
const atelierFields = [
  f('titre','Titre'),f('formationRef','Formation de référence','lookup',true,{lookup:'formations?statut=PUBLIEE'}),
  f('responsableId','Responsable','hidden',true,{initial:'@me'}),
  f('salle','Salle','text',true),f('debut','Début','datetime-local'),f('fin','Fin','datetime-local'),
  f('capacite','Capacité','number',true,{initial:20}),
];
const evaluationFields = [
  f('titre','Titre'),f('description','Description','textarea',false),f('formationRef','Formation','lookup',true,{lookup:'formations?statut=PUBLIEE'}),
  f('statut','Statut','select',true,{options:['BROUILLON','PUBLIEE','ARCHIVEE'],initial:'BROUILLON'}),
  f('dureeMinutes','Durée (minutes)','number',true,{initial:30}),f('scoreMinimum','Score minimum (%)','number',true,{initial:60}),
];
const eligibilityFields = [
  f('typeCertification','Type de certification','text',true,{initial:'JAVA'}),
  f('resultatIds','Résultats validés','multiLookup',true,{lookup:'tentatives',hint:'Sélectionnez les évaluations réussies dans la liste.'})
];
export const resources: Resource[] = [
  {id:'feedbacks',group:'assistance',title:'Avis',singular:'avis',intro:'Partagez votre expérience.',path:'feedbacks',columns:[c('titre','Avis'),c('note','Note','number')]},
  {id:'formations',group:'catalogue',title:'Formations',singular:'formation',intro:'Explorez les parcours pédagogiques et leurs prérequis.',path:'formations',
   columns:[c('titre','Formation'),c('categorie','Catégorie'),c('niveau','Niveau','status'),c('statut','Statut','status'),c('nombreModules','Modules','number'),c('dureeEstimeeHeures','Durée (h)','number')],
   fields:formationFields,createRoles:teacher,editRoles:teacher,deleteRoles:teacher,edit:true,remove:true,
   actions:[a('Modules','formations/{id}/modules'),a('Parcours recommandé','formations/{id}/parcours'),a('Publier','formations/{id}/publication','POST',teacher),a('Analyse d’impact','formations/{id}/impact','GET',teacher),a('Historique des versions','formations/{id}/versions','GET',teacher),a('Archiver','formations/{id}/archivage','POST',teacher,undefined,{danger:true})]},
  {id:'modules',group:'catalogue',title:'Modules',singular:'module',intro:'Organisez le contenu des formations.',path:'modules',viewRoles:teacher,
   columns:[c('titre','Module'),c('ordre','Ordre','number'),c('formationId','Formation','id')],fields:[f('formationId','Formation','lookup',true,{lookup:'formations'}),f('titre','Titre'),f('description','Description','textarea',false),f('ordre','Ordre','number',false,{initial:1})],createRoles:teacher,editRoles:teacher,deleteRoles:teacher,edit:true,remove:true},
  {id:'ressources',group:'catalogue',title:'Ressources',singular:'ressource',intro:'Gérez les supports d’apprentissage.',path:'ressources',viewRoles:teacher,
   columns:[c('titre','Ressource'),c('type','Type','status'),c('dureeMinutes','Minutes','number'),c('moduleId','Module','id')],fields:[f('moduleId','Module','lookup',true,{lookup:'modules'}),f('type','Type','select',true,{options:['VIDEO','PDF','DOCUMENT','LIEN','QUIZ','CODE'],initial:'LIEN'}),f('titre','Titre'),f('url','Lien HTTPS'),f('dureeMinutes','Durée (minutes)','number',false)],createRoles:teacher,editRoles:teacher,deleteRoles:teacher,edit:true,remove:true},
  {id:'prerequis',group:'catalogue',title:'Prérequis',singular:'prérequis',intro:'Définissez les dépendances de formation.',path:'prerequis',viewRoles:teacher,
   columns:[c('formationId','Formation','id'),c('requisTitre','Prérequis'),c('obligatoire','Obligatoire','boolean')],fields:[f('formationId','Formation','lookup',true,{lookup:'formations'}),f('requisId','Formation requise','lookup',true,{lookup:'formations'}),f('obligatoire','Obligatoire','checkbox',true,{initial:true})],createRoles:teacher,deleteRoles:teacher,remove:true},
  {id:'competitions',group:'competitions',title:'Compétitions',singular:'compétition',intro:'Découvrez les compétitions éducatives et leurs classements.',path:'competitions',
   columns:[c('titre','Compétition'),c('format','Format'),c('statut','Statut','status'),c('dateDebut','Début','date'),c('dateFin','Fin','date'),c('capaciteMax','Places','number')],fields:competitionFields,createRoles:organizer,editRoles:organizer,deleteRoles:organizer,edit:true,remove:true,
   actions:[a('Défis','competitions/{id}/defis'),a('Classement','competitions/{id}/classement'),a('Ouvrir','competitions/{id}/ouvrir','POST',organizer),a('Générer les phases','competitions/{id}/generer-phases','POST',organizer,[f('nombreManches','Nombre de manches','number',true,{initial:2}),f('maxDefisParManche','Défis par manche','number',true,{initial:3})]),a('Démarrer','competitions/{id}/demarrer','POST',organizer),a('Terminer','competitions/{id}/terminer','POST',organizer),a('Annuler','competitions/{id}/annuler','POST',organizer,undefined,{danger:true})]},
  {id:'defis',group:'competitions',title:'Défis',singular:'défi',intro:'Relevez des défis et gagnez des points.',path:'defis',columns:[c('titre','Défi'),c('difficulte','Difficulté','status'),c('statut','Statut','status'),c('pointsMax','Points','number'),c('dateLimite','Date limite','date')],
   fields:defiFields,createRoles:organizer,editRoles:organizer,deleteRoles:organizer,edit:true,remove:true,actions:[a('S’inscrire','participations','POST',['STUDENT'],undefined,{fixed:{defiId:'@id',userId:'@me'}}),a('Classement','defis/{id}/classement'),a('Publier','defis/{id}/publier','POST',organizer),a('Démarrer','defis/{id}/demarrer','POST',organizer),a('Terminer','defis/{id}/terminer','POST',organizer)]},
  {id:'participations',group:'competitions',title:'Participations',singular:'participation',intro:'Suivez votre progression et vos scores.',path:'participations',
   columns:[c('defiId','Défi','id'),c('statut','Statut','status'),c('score','Score','number'),c('scoreFinal','Score final','number'),c('dateInscription','Inscription','date')],
   actions:[a('Démarrer','participations/{id}/demarrer','POST',['STUDENT']),a('Soumettre','participations/{id}/soumettre','POST',['STUDENT']),a('Valider le score','participations/{id}/valider-score','POST',organizer,[f('score','Score','number',true)]),a('Annuler','participations/{id}/annuler','POST',['STUDENT','ORGANIZER'],undefined,{danger:true})]},
  {id:'ateliers',group:'ateliers',title:'Ateliers',singular:'atelier',intro:'Trouvez un atelier pratique et réservez une place.',path:'ateliers',
   columns:[c('titre','Atelier'),c('salle','Salle'),c('debut','Début','date'),c('fin','Fin','date'),c('capacite','Capacité','number')],
   fields:atelierFields,createRoles:workshop,editRoles:workshop,deleteRoles:workshop,edit:true,remove:true,
   actions:[a('Réserver une place','reservations','POST',['STUDENT'],undefined,{fixed:{atelierId:'@id',etudiantId:'@me'}}),a('Créneau','ateliers/{id}/creneau'),a('Planifier','ateliers/{id}/planifier','POST',workshop,[f('debut','Début de la plage','datetime-local'),f('fin','Fin de la plage','datetime-local')]),a('Replanifier','ateliers/{id}/replanifier','POST',workshop,[f('debut','Début de la plage','datetime-local'),f('fin','Fin de la plage','datetime-local')]),a('Valider les présences','ateliers/{id}/presences','PUT',workshop,[f('presents','Étudiants présents','multiLookup',false,{lookup:'reservations?atelierId={id}',lookupValue:'etudiantId',hint:'Cochez les participants présents.'})])]},
  {id:'reservations',group:'ateliers',title:'Réservations',singular:'réservation',intro:'Consultez vos réservations et leur état.',path:'reservations',
   columns:[c('atelierId','Atelier','id'),c('statut','Statut','status'),c('presence','Présence','status'),c('creneauId','Créneau','id')],
   fields:[f('atelierId','Atelier','lookup',true,{lookup:'ateliers'}),f('etudiantId','Étudiant','hidden',true,{initial:'@me'})],createRoles:['STUDENT'],actions:[a('Annuler','reservations/{id}','PATCH',['STUDENT','WORKSHOP_MANAGER'],undefined,{fixed:{statut:'ANNULEE'},danger:true}),a('Réactiver','reservations/{id}','PATCH',['STUDENT','WORKSHOP_MANAGER'],undefined,{fixed:{statut:'CONFIRMEE'}})]},
  {id:'salles',group:'ateliers',title:'Salles',singular:'salle',intro:'Gérez les lieux et les capacités.',path:'salles',viewRoles:workshop,
   columns:[c('nom','Salle'),c('capacite','Capacité','number')],fields:[f('nom','Nom'),f('capacite','Capacité','number',true,{initial:20})],createRoles:workshop,deleteRoles:workshop,remove:true,actions:[a('Modifier','salles/{id}','PUT',workshop,[f('nom','Nom'),f('capacite','Capacité','number')])]},
  {id:'evaluations',group:'evaluations',title:'Évaluations',singular:'évaluation',intro:'Testez votre niveau et obtenez des résultats vérifiables.',path:'evaluations',
   columns:[c('titre','Évaluation'),c('statut','Statut','status'),c('dureeMinutes','Durée (min)','number'),c('scoreMinimum','Minimum (%)','number')],
   fields:evaluationFields,createRoles:teacher,editRoles:teacher,deleteRoles:teacher,edit:true,remove:true,
   actions:[a('Passer l’évaluation','evaluations/{id}/generer','POST',['STUDENT'],undefined,{mode:'quiz'}),a('Publier','evaluations/{id}/publication','POST',teacher),a('Analyse d’impact','evaluations/{id}/impact','GET',teacher)]},
  {id:'questions',group:'evaluations',title:'Questions',singular:'question',intro:'Construisez le questionnaire de chaque évaluation.',path:'questions',viewRoles:teacher,
   columns:[c('enonce','Énoncé'),c('ordre','Ordre','number'),c('points','Points','number'),c('evaluationId','Évaluation','id')],
   fields:[f('evaluationId','Évaluation','lookup',true,{lookup:'evaluations'}),f('enonce','Énoncé','textarea'),f('options','Choix de réponse','options',true),f('bonneReponse','Bonne réponse','select',true,{options:['A','B','C','D'],initial:'A'}),f('points','Points','number',true,{initial:10}),f('ordre','Ordre','number',true,{initial:1})],createRoles:teacher,editRoles:teacher,deleteRoles:teacher,edit:true,remove:true},
  {id:'tentatives',group:'evaluations',title:'Tentatives',singular:'tentative',intro:'Retrouvez vos résultats et votre progression.',path:'tentatives',
   columns:[c('evaluationId','Évaluation','id'),c('statut','Statut','status'),c('score','Score (%)','number'),c('dateDebut','Date','date')],actions:[a('Résultat détaillé','tentatives/{id}')]},
  {id:'portfolios',group:'portfolio',title:'Portfolios',singular:'portfolio',intro:'Rassemblez vos preuves, projets et compétences.',path:'portfolios',
   columns:[c('id','Portfolio','id'),c('visibilite','Visibilité','status'),c('publie','Publié','boolean'),c('misAJourLe','Mise à jour','date')],
   fields:[f('visibilite','Visibilité','select',true,{options:['PRIVEE','PUBLIQUE'],initial:'PRIVEE'})],createRoles:all,editRoles:all,deleteRoles:all,edit:true,remove:true,
   actions:[a('Publier','portfolios/{id}/publication','POST',all),a('Ajouter une réalisation','realisations','POST',all,[f('type','Type','select',true,{options:['FORMATION','EVALUATION','COMPETITION','ATELIER','PROJET','AUTRE']}),f('sourceRef','Acquis associé','source')],{fixed:{portfolioId:'@id'}}),a('Vérifier l’éligibilité','certificats/eligibilite','POST',all,eligibilityFields,{fixed:{portfolioId:'@id'},mode:'result'}),a('Émettre un certificat','certificats/emission','POST',certifier,eligibilityFields,{fixed:{portfolioId:'@id'}})]},
  {id:'realisations',group:'portfolio',title:'Réalisations',singular:'réalisation',intro:'Valorisez vos réalisations et ajoutez des preuves.',path:'realisations',
   columns:[c('sourceRef','Référence'),c('type','Type','status'),c('brouillon','Brouillon','boolean'),c('portfolioId','Portfolio','id')],
   fields:[f('portfolioId','Portfolio','lookup',true,{lookup:'portfolios'}),f('type','Type','select',true,{options:['FORMATION','EVALUATION','COMPETITION','ATELIER','PROJET','AUTRE']}),f('sourceRef','Acquis associé','source')],createRoles:all,editRoles:all,deleteRoles:all,edit:true,remove:true,
   actions:[a('Preuves','preuves/realisations/{id}'),a('Ajouter une preuve','preuves','POST',all,[f('lien','Lien HTTPS'),f('empreinte','Empreinte SHA-256 (64 caractères)')],{fixed:{realisationId:'@id'}}),a('Publier','realisations/{id}/publication','POST',all)]},
  {id:'certificats',group:'portfolio',title:'Certificats',singular:'certificat',intro:'Consultez et vérifiez les certificats de compétences.',path:'certificats',
   columns:[c('typeCertification','Certification'),c('statut','Statut','status'),c('code','Code'),c('emisLe','Émission','date')],
   actions:[a('Vérifier le certificat','certificats/verifier/{code}','GET',all),a('Révoquer','certificats/{id}/revocation','PATCH',certifier,[f('motif','Motif','textarea')],{danger:true})]},
];

export const iconPaths: Record<string,string> = {
 message:'M4 5h16v12H8l-4 4z M8 9h8 M8 13h5',
 dashboard:'M3 3h7v7H3z M14 3h7v7h-7z M3 14h7v7H3z M14 14h7v7h-7z',
 book:'M4 19V5a2 2 0 0 1 2-2h14v16H6a2 2 0 0 0 0 4h14 M8 7h8 M8 11h6',
 trophy:'M8 21h8 M12 17v4 M7 4h10v5a5 5 0 0 1-10 0z M7 6H4v2a4 4 0 0 0 4 4 M17 6h3v2a4 4 0 0 1-4 4',
 calendar:'M3 6h18v15H3z M7 3v6 M17 3v6 M3 11h18 M8 15h2 M14 15h2',
 clipboard:'M8 4H5v17h14V4h-3 M8 3h8v4H8z M8 12h8 M8 16h5',
 award:'M12 3a6 6 0 1 0 0 12 6 6 0 0 0 0-12 M8 14l-2 8 6-3 6 3-2-8 M10 9l1 1 3-3',
 search:'M10 4a6 6 0 1 0 0 12 6 6 0 0 0 0-12 M15 15l5 5',
 plus:'M12 5v14 M5 12h14',arrow:'M5 12h14 M13 6l6 6-6 6',chevron:'M9 18l6-6-6-6',
 refresh:'M20 11a8 8 0 1 0-2 7 M20 4v7h-7',logout:'M10 4H4v16h6 M14 8l4 4-4 4 M8 12h10',
 menu:'M4 6h16 M4 12h16 M4 18h16',close:'M6 6l12 12 M18 6L6 18',check:'M5 12l4 4L19 6',
 shield:'M12 3l8 3v6c0 5-4 8-8 10-4-2-8-5-8-10V6z M8 12l3 3 5-6',
 eye:'M2 12s4-7 10-7 10 7 10 7-4 7-10 7-10-7-10-7z M12 9a3 3 0 1 0 0 6 3 3 0 0 0 0-6',
 edit:'M4 20l4-1 12-12-4-4L4 15z M13 6l4 4',trash:'M3 6h18 M8 6V3h8v3 M6 6l1 15h10l1-15 M10 10v7 M14 10v7',
 info:'M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18 M12 11v6 M12 7h.01',
 layers:'M12 3l9 5-9 5-9-5z M3 12l9 5 9-5 M3 16l9 5 9-5',
};




