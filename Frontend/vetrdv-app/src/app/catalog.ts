export const sections: Record<string,string>={
  home:'Vue d’ensemble',animals:'Animaux',appointments:'Rendez-vous',planning:'Mon planning',emergencies:'Urgences',
  'medical-records':'Dossiers médicaux', notifications:'Notifications',clinics:'Cliniques',
  vets:'Vétérinaires',consultations:'Consultations',vaccinations:'Vaccinations',prescriptions:'Ordonnances',templates:'Modèles',users:'Comptes',tech:'Coulisses techniques'
};
export const fields:Record<string,string>={
 animals:'nom espece race dateNaissance ownerId',clinics:'nom adresse ville',
 vets:'userId clinicId',
 emergencies:'ownerId animalId description symptoms location',
 'medical-records':'animalId allergies medicalHistory notes',templates:'code sujet corps',
 consultations:'medicalRecordId veterinarianId appointmentId consultationDate reason diagnosis treatment notes',
 vaccinations:'medicalRecordId veterinarianId vaccineName vaccinationDate nextDueDate batchNumber notes',
 prescriptions:'medicalRecordId veterinarianId consultationId medicationName dosage frequency duration prescriptionDate instructions',
 users:'prenom nom email motDePasse role statut',assign:'vetId',login:'email motDePasse',
 priority:'priority', notifications:'userId typeNotif canal contenu'
};
export const labels:Record<string,string>={
 medicalRecordId:'Dossier',veterinarianId:'Vétérinaire',appointmentId:'Rendez-vous',consultationId:'Consultation',consultationDate:'Date de consultation',reason:'Motif',diagnosis:'Diagnostic',treatment:'Traitement',vaccineName:'Vaccin',vaccinationDate:'Date de vaccination',nextDueDate:'Prochain rappel',batchNumber:'Lot',medicationName:'Médicament',dosage:'Dosage',frequency:'Fréquence',duration:'Durée',prescriptionDate:'Date de prescription',instructions:'Instructions',
 nom:'Nom',prenom:'Prénom',espece:'Espèce',race:'Race',dateNaissance:'Date de naissance',ownerId:'Propriétaire',userId:'Compte utilisateur',
 clinicId:'Clinique',clinic:'Clinique',adresse:'Adresse',ville:'Ville',vetId:'Vétérinaire',
 animalId:'Animal',motif:'Motif',dateHeure:'Date et heure',description:'Description',symptoms:'Symptômes',location:'Lieu',
 allergies:'Allergies',medicalHistory:'Antécédents',notes:'Notes',code:'Code',sujet:'Sujet',corps:'Message',creationDate:'Créé le',
 email:'Adresse e-mail',motDePasse:'Mot de passe',role:'Rôle',priority:'Priorité',typeNotif:'Type',canal:'Canal',
 contenu:'Message',statut:'État',status:'État',createdAt:'Reçue le',updatedAt:'Modifié le',
 assignedAt:'Prise en charge le',resolvedAt:'Résolue le'
};
export const refs: Record<string,string>={medicalRecordId:'medical-records',veterinarianId:'vets',appointmentId:'appointments',consultationId:'consultations',ownerId:'users',userId:'users',clinicId:'clinics',vetId:'vets',animalId:'animals'};
export const options:Record<string,string[]>={espece:['CHIEN','CHAT','OISEAU','AUTRE'],statut:['ACTIVE','INACTIVE'],role:['OWNER','VET','ADMIN'],typeNotif:['CONFIRMATION','RAPPEL','ANNULATION'],canal:['EMAIL','SMS','IN_APP'],priority:['LOW','MEDIUM','HIGH','CRITICAL']};
/** Libellés lisibles des statuts et priorités. */
export const states:Record<string,string>={PENDING:'En attente',CONFIRMED:'Confirmé',DONE:'Terminé',CANCELLED:'Annulé',ASSIGNED:'Prise en charge',IN_PROGRESS:'En cours',RESOLVED:'Résolue',READ:'Lue',ACTIVE:'Actif',INACTIVE:'Inactif',
 LOW:'Faible',MEDIUM:'Moyenne',HIGH:'Haute',CRITICAL:'Critique',OWNER:'Propriétaire',VET:'Vétérinaire',ADMIN:'Administrateur',
 CHIEN:'Chien',CHAT:'Chat',OISEAU:'Oiseau',AUTRE:'Autre'};
