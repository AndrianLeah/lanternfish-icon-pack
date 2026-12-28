/** The address of a GitHub form with its `fields` filled in; `form` may already name its template. */
export function filledIn(form, fields) {
  const said = Object.entries(fields).map(([name, text]) => `${name}=${encodeURIComponent(text)}`);
  return `${form}${form.includes("?") ? "&" : "?"}${said.join("&")}`;
}
