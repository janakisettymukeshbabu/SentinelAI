export interface CsvColumn<T> {
  header: string;
  key: keyof T | ((row: T) => string | number | boolean | null | undefined);
}

export function exportToCsv<T>(filename: string, columns: CsvColumn<T>[], data: T[]) {
  if (!data || !data.length) {
    console.warn('No data to export');
    return;
  }

  // 1. Build Header Row
  const headers = columns.map(c => `"${c.header.replace(/"/g, '""')}"`).join(',');

  // 2. Build Data Rows
  const rows = data.map(row => {
    return columns.map(col => {
      let value: any = '';
      
      if (typeof col.key === 'function') {
        try {
          value = col.key(row);
        } catch (e) {
          value = '';
        }
      } else {
        value = row[col.key];
      }

      // Handle null/undefined
      if (value === null || value === undefined) {
        value = '';
      } else if (typeof value === 'object') {
        // If it's an object/array, try to stringify it, or just use a fallback
        try {
          value = JSON.stringify(value);
        } catch {
          value = String(value);
        }
      } else {
        value = String(value);
      }

      // Escape quotes and wrap in quotes
      return `"${String(value).replace(/"/g, '""')}"`;
    }).join(',');
  });

  // 3. Combine
  const csvContent = [headers, ...rows].join('\n');

  // 4. Trigger Download via Blob
  const blob = new Blob([csvContent], { type: 'text/csv;charset=utf-8;' });
  const url = URL.createObjectURL(blob);
  
  const link = document.createElement('a');
  link.setAttribute('href', url);
  link.setAttribute('download', `${filename}_${new Date().toISOString().split('T')[0]}.csv`);
  link.style.display = 'none';
  
  document.body.appendChild(link);
  link.click();
  
  // 5. Cleanup
  document.body.removeChild(link);
  URL.revokeObjectURL(url);
}
