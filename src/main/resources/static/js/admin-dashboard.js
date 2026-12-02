if (typeof Chart !== 'undefined') {
    document.querySelectorAll('[data-dashboard-chart]').forEach(panel => {
        const canvas = panel.querySelector('canvas');
        if (!canvas) {
            return;
        }
        const rows = Array.from(panel.querySelectorAll('tbody tr'));
        const labels = rows.map(row => row.cells[0].textContent.trim());
        const data = rows.map(row => Number(row.cells[1].textContent));
        const horizontal = canvas.dataset.kind === 'horizontal';
        const line = canvas.dataset.kind === 'line';
        const countAxis = horizontal ? 'x' : 'y';
        const container = panel.querySelector('[data-chart-container]');

        container.hidden = false;
        new Chart(canvas, {
            type: line ? 'line' : 'bar',
            data: {
                labels,
                datasets: [{
                    label: canvas.dataset.unit,
                    data,
                    backgroundColor: line ? '#0d6efd22' : '#0d6efd',
                    borderColor: '#0d6efd',
                    borderRadius: 4,
                    fill: line
                }]
            },
            options: {
                indexAxis: horizontal ? 'y' : 'x',
                responsive: true,
                maintainAspectRatio: false,
                animation: false,
                plugins: { legend: { display: false } },
                scales: {
                    [countAxis]: { beginAtZero: true, ticks: { precision: 0 } }
                }
            }
        });
        panel.querySelector('details').open = false;
    });
}
