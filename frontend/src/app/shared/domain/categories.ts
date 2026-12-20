export const categories = [
  "SOPORTE",
  "VENTAS",
  "FACTURACION",
  "INFORMATICA",
] as const;
export type Category = (typeof categories)[number];
export type Level = 1 | 2 | 3 | 4 | 5;
export const levels: Level[] = [1, 2, 3, 4, 5];
export const categoryNames: Record<Category, string> = {
  SOPORTE: "Soporte",
  VENTAS: "Ventas",
  FACTURACION: "Facturación",
  INFORMATICA: "Informática",
};
export const colors: Record<Category, string> = {
  SOPORTE: "#6957ed",
  FACTURACION: "#37bfa8",
  INFORMATICA: "#599afa",
  VENTAS: "#ffb454",
};
export const groups: Category[] = [
  "SOPORTE",
  "FACTURACION",
  "INFORMATICA",
  "VENTAS",
];
export const labels = categoryNames;
export const priority = [
  "Sin nivel",
  "Muy baja",
  "Baja",
  "Media",
  "Alta",
  "Crítica",
];
