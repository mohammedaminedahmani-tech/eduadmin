import { CurrencyPipe, DecimalPipe } from '@angular/common';
import { Component, ElementRef, computed, effect, input, viewChild } from '@angular/core';
import {
  ArcElement,
  BarController,
  BarElement,
  CategoryScale,
  Chart,
  DoughnutController,
  LinearScale,
  Tooltip,
} from 'chart.js';
import { ChartData } from '../core/models';

Chart.register(
  ArcElement,
  BarController,
  BarElement,
  CategoryScale,
  DoughnutController,
  LinearScale,
  Tooltip,
);

const SERIES = ['#257de0', '#f47230', '#00b894', '#f2a600'];
/** Un même statut garde toujours sa couleur, même si un autre est absent. */
const LABEL_COLORS: Record<string, string> = {
  'En attente': '#f2a600',
  Acceptée: '#257de0',
  Refusée: '#ec4647',
  Soldée: '#00b894',
  'En cours de vérification': '#f2a600',
  'Reste à payer': '#cbd5e1',
  'Reste à encaisser': '#cbd5e1',
};

/** Graphique du tableau de bord, avec ses valeurs écrites en clair à côté. */
@Component({
  selector: 'app-chart-card',
  imports: [CurrencyPipe, DecimalPipe],
  template: `
    <section class="panel">
      <h2>{{ chart().title }}</h2>
      @if (isEmpty()) {
        <p class="empty">Aucune donnée pour le moment.</p>
      } @else {
        <div>
          <div class="plot"><canvas #canvas aria-hidden="true"></canvas></div>
          <ul [attr.aria-label]="chart().title">
            @for (point of chart().points; track point.label; let i = $index) {
              <li>
                @if (isDoughnut()) {
                  <span class="dot" [style.background]="colors()[i]"></span>
                }
                <span>{{ point.label }}</span>
                <strong>
                  {{ chart().unit ? (point.value | currency) : (point.value | number) }}
                </strong>
              </li>
            }
          </ul>
        </div>
      }
    </section>
  `,
  styles: `
    section {
      height: 100%;
      padding: 18px 20px;
    }
    h2 {
      margin: 0 0 14px;
      font-size: 16px;
      font-weight: 600;
    }
    .plot {
      position: relative;
      height: 220px;
      min-width: 0;
    }
    ul {
      margin: 14px 0 0;
      padding: 0;
      list-style: none;
    }
    li {
      display: flex;
      align-items: center;
      gap: 8px;
      padding: 3px 0;
      color: #475569;
    }
    strong {
      margin-left: auto;
      padding-left: 12px;
      color: #1f2937;
      font-variant-numeric: tabular-nums;
      white-space: nowrap;
    }
    .dot {
      flex: none;
      width: 10px;
      height: 10px;
      border-radius: 50%;
    }
  `,
})
export class ChartCard {
  readonly chart = input.required<ChartData>();

  protected readonly isDoughnut = computed(() => this.chart().type === 'DOUGHNUT');
  protected readonly isEmpty = computed(() => this.chart().points.every((p) => p.value === 0));
  protected readonly colors = computed(() =>
    this.chart().points.map((point, i) =>
      // Barres : une seule série, donc une seule couleur
      this.isDoughnut() ? (LABEL_COLORS[point.label] ?? SERIES[i % SERIES.length]) : SERIES[0],
    ),
  );

  private readonly canvas = viewChild<ElementRef<HTMLCanvasElement>>('canvas');

  constructor() {
    effect((onCleanup) => {
      const canvas = this.canvas()?.nativeElement;
      if (canvas) {
        const drawing = this.draw(canvas);
        onCleanup(() => drawing.destroy());
      }
    });
  }

  private draw(canvas: HTMLCanvasElement): Chart {
    const { points, unit } = this.chart();
    const data = {
      labels: points.map((point) => point.label),
      datasets: [{ data: points.map((point) => point.value), backgroundColor: this.colors() }],
    };
    const format = (value: number) => value.toLocaleString('fr-FR') + (unit ? ` ${unit}` : '');

    if (this.isDoughnut()) {
      return new Chart(canvas, {
        type: 'doughnut',
        data,
        options: {
          maintainAspectRatio: false,
          cutout: '65%',
          borderColor: '#fff',
          plugins: {
            tooltip: { callbacks: { label: (item) => ` ${format(item.parsed)}` } },
          },
        },
      });
    }
    return new Chart(canvas, {
      type: 'bar',
      data,
      options: {
        maintainAspectRatio: false,
        datasets: { bar: { maxBarThickness: 28, borderRadius: 4 } },
        scales: {
          x: { grid: { display: false }, ticks: { color: '#64748b' } },
          y: {
            beginAtZero: true,
            border: { display: false },
            grid: { color: '#e8edf4' },
            ticks: {
              color: '#64748b',
              maxTicksLimit: 5,
              // Un nombre d'inscriptions est toujours entier
              precision: unit ? undefined : 0,
              callback: (value) => Number(value).toLocaleString('fr-FR'),
            },
          },
        },
        plugins: {
          tooltip: { callbacks: { label: (item) => ` ${format(item.parsed.y ?? 0)}` } },
        },
      },
    });
  }
}
