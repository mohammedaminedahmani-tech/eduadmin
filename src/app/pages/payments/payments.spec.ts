import { HttpTestingController } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Payment, Role } from '../../core/models';
import {
  cancelDialog,
  choose,
  connectAs,
  findButton,
  openedDialog,
  pageOf,
  shownMessage,
  type,
} from '../../core/testing';
import { Payments } from './payments';

const PAYMENT: Payment = {
  id: 5,
  date: '2026-12-01',
  amount: 9000,
  type: 'TRANSFER',
  status: 'CREATED',
  rejectionReason: null,
  hasFile: true,
  processedAt: null,
  processedBy: null,
  enrollmentId: 1,
  studentCode: '112233',
  studentName: 'Mohamed Alami',
  programCode: 'GLSID',
  academicYear: '2026-2027',
};

describe('Paiements', () => {
  let http: HttpTestingController;
  let fixture: ComponentFixture<Payments>;

  async function open(role: Role): Promise<void> {
    http = connectAs(role);
    fixture = TestBed.createComponent(Payments);
    flushList(PAYMENT);
    await fixture.whenStable();
  }

  function flushList(payment: Payment): void {
    http
      .expectOne((r) => r.method === 'GET' && r.url.endsWith('/payments'))
      .flush(pageOf([payment]));
  }

  async function click(root: ParentNode, label: string): Promise<void> {
    findButton(root, label)!.click();
    await fixture.whenStable();
  }

  it.each(['Valider', 'Refuser'])('ne fait rien quand on annule « %s »', async (action) => {
    await open('COMPTABLE');
    await click(fixture.nativeElement, action);
    await cancelDialog();
    http.verify(); // aucune requête envoyée
    expect(shownMessage()).toBeUndefined();
  });

  it('valide un paiement puis actualise son statut', async () => {
    await open('COMPTABLE');
    await click(fixture.nativeElement, 'Valider');
    await click(openedDialog(), 'Valider');
    const request = await vi.waitFor(() =>
      http.expectOne((r) => r.url.endsWith('/payments/5/validate')),
    );
    request.flush({ ...PAYMENT, status: 'VALIDATED' });
    flushList({ ...PAYMENT, status: 'VALIDATED' });
    await fixture.whenStable();
    expect(shownMessage()).toContain('Paiement de Mohamed Alami validé');
    expect(fixture.nativeElement.querySelector('tbody .chip').textContent).toBe('Validé');
    expect(findButton(fixture.nativeElement, 'Valider')).toBeUndefined();
  });

  it("affiche l'erreur et actualise la liste si un collègue a déjà traité le paiement", async () => {
    await open('COMPTABLE');
    await click(fixture.nativeElement, 'Valider');
    await click(openedDialog(), 'Valider');
    const request = await vi.waitFor(() =>
      http.expectOne((r) => r.url.endsWith('/payments/5/validate')),
    );
    request.flush({ message: 'Déjà traité' }, { status: 409, statusText: 'Conflict' });
    flushList({ ...PAYMENT, status: 'REJECTED' });
    await fixture.whenStable();
    expect(shownMessage()).toContain('Déjà traité');
  });

  describe("dépôt par l'étudiant", () => {
    beforeEach(async () => {
      await open('ETUDIANT');
      await click(fixture.nativeElement, 'Déposer un paiement');
      http
        .expectOne((r) => r.url.endsWith('/enrollments') && r.params.get('status') === 'APPROVED')
        .flush(pageOf([{ id: 1, programCode: 'GLSID', academicYear: '2026-2027' }]));
      await fixture.whenStable();
    });

    async function chooseFile(name: string): Promise<File> {
      const file = new File(['%PDF-1.4'], name);
      const input = openedDialog().querySelector<HTMLInputElement>('input[type=file]')!;
      Object.defineProperty(input, 'files', { value: [file], configurable: true });
      input.dispatchEvent(new Event('change'));
      await fixture.whenStable();
      return file;
    }

    it('ne montre aucun message quand on annule', async () => {
      await cancelDialog();
      http.verify();
      expect(shownMessage()).toBeUndefined();
    });

    it("n'envoie pas un formulaire incomplet ou un fichier qui n'est pas un PDF", async () => {
      await click(openedDialog(), 'Envoyer');
      expect(openedDialog().textContent).toContain('Le justificatif est obligatoire');
      await chooseFile('photo.png');
      expect(openedDialog().textContent).toContain('doit être un fichier PDF');
      http.verify();
    });

    it('envoie le paiement avec son justificatif', async () => {
      const file = await chooseFile('recu.pdf');
      type(openedDialog(), 'amount', '4000');
      expect(await choose(fixture, openedDialog(), 'type', 'Virement')).toBe('Virement');
      await click(openedDialog(), 'Envoyer');

      const request = http.expectOne((r) => r.method === 'POST' && r.url.endsWith('/payments'));
      const body = request.request.body as FormData;
      expect(body.get('amount')).toBe('4000');
      expect(body.get('type')).toBe('TRANSFER');
      expect(body.get('enrollmentId')).toBe('1');
      expect((body.get('file') as File).name).toBe(file.name);

      request.flush(PAYMENT);
      await vi.waitFor(() => flushList(PAYMENT));
      expect(shownMessage()).toContain('Paiement envoyé');
    });
  });
});
