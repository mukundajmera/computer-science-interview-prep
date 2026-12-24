import Link from "next/link";

interface ContentSectionProps {
  title?: string;
  titleHref?: string;
  description?: string;
  children: React.ReactNode;
  className?: string;
}

export function ContentSection({
  title,
  titleHref,
  description,
  children,
  className = "mt-6",
}: ContentSectionProps) {
  return (
    <section className={className}>
      {title ? (
        <h2 className="text-lg font-semibold">
          {titleHref ? <Link href={titleHref}>{title}</Link> : title}
        </h2>
      ) : null}
      {description ? (
        <p className="mt-1 text-sm text-muted">{description}</p>
      ) : null}
      <div className={title || description ? "mt-3" : undefined}>{children}</div>
    </section>
  );
}
