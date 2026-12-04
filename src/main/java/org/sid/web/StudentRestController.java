package org.sid.web;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.sid.dto.PaymentDto;
import org.sid.dto.StudentDto;
import org.sid.dto.StudentRequest;
import org.sid.entites.PaymentStatus;
import org.sid.entites.PaymentType;
import org.sid.service.PaymentService;
import org.sid.service.StudentService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import jakarta.validation.Valid;

@RestController
@CrossOrigin("*")
public class StudentRestController {

    private final StudentService studentService;
    private final PaymentService paymentService;

    public StudentRestController(StudentService studentService, PaymentService paymentService) {
        this.studentService = studentService;
        this.paymentService = paymentService;
    }

    // ===================== STUDENTS =====================

    @GetMapping("/students")
    public List<StudentDto> allStudents() {
        return studentService.findAll();
    }

    @PostMapping("/students")
    public StudentDto saveStudent(@Valid @RequestBody StudentRequest request) {
        return studentService.create(request);
    }

    @GetMapping("/students/{code}")
    public StudentDto getStudentByCode(@PathVariable("code") String code) {
        return studentService.findByCode(code);
    }

    @GetMapping("/studentsByProgram")
    public List<StudentDto> getStudentsByProgram(@RequestParam("programId") String programId) {
        return studentService.findByProgram(programId);
    }

    // ===================== PAYMENTS =====================

    @GetMapping("/payments")
    public List<PaymentDto> allPayments() {
        return paymentService.findAll();
    }

    @GetMapping("/payments/{id}")
    public PaymentDto getPaymentById(@PathVariable("id") Long id) {
        return paymentService.findById(id);
    }

    @GetMapping("/students/{code}/payments")
    public List<PaymentDto> getPaymentsByStudent(@PathVariable("code") String code) {
        return paymentService.findByStudent(code);
    }

    @GetMapping("/paymentsByStatus")
    public List<PaymentDto> getPaymentsByStatus(@RequestParam("status") PaymentStatus status) {
        return paymentService.findByStatus(status);
    }

    @PutMapping("/payments/{paymentId}/updateStatus")
    public PaymentDto updatePaymentStatus(@PathVariable("paymentId") Long paymentId,
                                          @RequestParam("status") PaymentStatus status) {
        return paymentService.updatePaymentStatus(status, paymentId);
    }

    @PostMapping(path = "/payments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public PaymentDto savePayment(@RequestParam("file") MultipartFile file,
                                  @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                  @RequestParam("amount") BigDecimal amount,
                                  @RequestParam("type") PaymentType type,
                                  @RequestParam("enrollmentId") Long enrollmentId) throws IOException {
        return paymentService.savePayment(file, date, amount, type, enrollmentId);
    }

    @GetMapping(path = "/payments/{id}/file", produces = MediaType.APPLICATION_PDF_VALUE)
    public byte[] getPaymentFile(@PathVariable("id") Long id) throws IOException {
        return paymentService.getPaymentFile(id);
    }
}
