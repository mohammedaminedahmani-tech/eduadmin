import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

// Structure des données reçues depuis l'API Spring Boot
export interface StudentData {
  id: string;
  code: string;
  firstName: string;
  lastName: string | null;
  programId: string;
}

@Injectable({
  providedIn: 'root',
})
export class Student {

  private http = inject(HttpClient);

  private apiUrl = 'http://localhost:8181/students';

  // Récupérer tous les étudiants (GET)
  getStudents(): Observable<StudentData[]> {
    return this.http.get<StudentData[]>(this.apiUrl);
  }

  // Ajouter un étudiant (POST)
  addStudent(student: Omit<StudentData, 'id'>): Observable<StudentData> {
    return this.http.post<StudentData>(this.apiUrl, student);
  }
}