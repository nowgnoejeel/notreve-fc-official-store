export function ErrorMessage({ error, className = '' }: { error: Error | null; className?: string }) {
  return (
    error && (
      <p role="alert" className={`text-sm text-danger ${className}`}>
        {error.message}
      </p>
    )
  );
}
