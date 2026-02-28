---
description: 'Markdown standards for technical documentation'
applyTo: '**/*.md'
---

## Structure

- Use `##` for major sections, `###` for subsections. Avoid `####` or deeper.
- Do not use H1 (`#`) — it is reserved for the document title or auto-generated.
- Keep documents focused and scannable. Prefer bullet lists over long prose.

## Formatting

- Use `-` for unordered lists, `1.` for ordered lists. Indent nested lists with two spaces.
- Use fenced code blocks with language specifiers (e.g., ` ```java`, ` ```bash`).
- Use markdown tables for tabular data. Align columns with `|`.
- Use `[text](URL)` for links. Ensure URLs are valid.
- Separate sections with a single blank line. Avoid excessive whitespace.

## Front Matter

- Include YAML front matter (`---`) when the file serves as a Copilot instruction
  or Docusaurus page.
- Required fields for instruction files: `description`, `applyTo`.
- No author, alias, or publication metadata is needed — this is a solo project.

## Content Guidelines

- Write concise, technical prose. Assume the reader is a developer.
- Keep line length reasonable (≤ 400 characters) but do not hard-wrap at 80.
- Use inline code (`` ` ``) for class names, field names, file paths, and commands.
- Prefer concrete examples over abstract descriptions.
