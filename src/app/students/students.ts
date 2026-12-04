import { Component, OnInit, ChangeDetectorRef } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Student, StudentData } from '../services/student';

@Component({
  selector: 'app-students',
  imports: [FormsModule],
  templateUrl: './students.html',
  styleUrl: './students.css',
})
export class Students implements OnInit {

  students: StudentData[] = [];

  // Affichage du formulaire
  showForm = false;

  // Données saisies dans le formulaire
  newStudent = {
    code: '',
    firstName: '',
    lastName: '',
    programId: ''
  };

  // Messages affichés à l'utilisateur
  successMessage = '';
  errorMessage = '';

  constructor(
    private studentService: Student,
    private cdr: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    this.loadStudents();
  }

  // Charger la liste depuis l'API (GET)
  loadStudents(): void {
    this.studentService.getStudents().subscribe({
      next: (data) => {
        this.students = data;
        console.log('Étudiants récupérés :', this.students);
        this.cdr.detectChanges();
      },
      error: (err) => {
        console.error('Erreur lors de la récupération des étudiants :', err);
      }
    });
  }

  // Ouvrir / fermer le formulaire
  toggleForm(): void {
    this.showForm = !this.showForm;
    this.successMessage = '';
    this.errorMessage = '';
  }

  // Enregistrer le nouvel étudiant (POST)
  saveStudent(): void {
    // On repart de zéro à chaque tentative
    this.successMessage = '';
    this.errorMessage = '';

    if (!this.newStudent.code || !this.newStudent.firstName || !this.newStudent.programId) {
      this.errorMessage = 'Le code, le prénom et le programme sont obligatoires.';
      return;
    }

    this.studentService.addStudent(this.newStudent).subscribe({
      next: (created) => {
        this.students = [...this.students, created];
        this.successMessage = `Étudiant ${created.firstName} ajouté avec succès.`;
        this.resetForm();
        this.showForm = false;
        this.cdr.detectChanges();
      },
      error: (err) => {
        console.error("Erreur lors de l'ajout :", err);
        this.errorMessage = "Erreur lors de l'ajout (ce code existe peut-être déjà).";
        this.cdr.detectChanges();
      }
    });
  }

  // Vider le formulaire
  resetForm(): void {
    this.newStudent = { code: '', firstName: '', lastName: '', programId: '' };
  }
}