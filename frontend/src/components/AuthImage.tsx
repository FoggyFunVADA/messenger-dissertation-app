import { useEffect, useState } from 'react';
import { api } from '@/lib/api';

interface AuthImageProps {
  src: string;
  alt: string;
  className?: string;
}

export default function AuthImage({ src, alt, className }: AuthImageProps) {
  const [objectUrl, setObjectUrl] = useState<string | null>(null);

  useEffect(() => {
    let revoked = false;
    let nextUrl: string | null = null;

    api.get(src, { responseType: 'blob' }).then((response) => {
      if (revoked) return;
      nextUrl = URL.createObjectURL(response.data);
      setObjectUrl(nextUrl);
    });

    return () => {
      revoked = true;
      if (nextUrl) URL.revokeObjectURL(nextUrl);
    };
  }, [src]);

  if (!objectUrl) {
    return <div className={className} />;
  }

  return <img src={objectUrl} alt={alt} className={className} />;
}
