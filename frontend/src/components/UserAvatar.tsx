import AuthImage from '@/components/AuthImage';

interface UserAvatarProps {
  name?: string;
  avatarUrl?: string;
  className?: string;
}

export default function UserAvatar({ name, avatarUrl, className = 'h-9 w-9' }: UserAvatarProps) {
  const initial = (name || '?').trim()[0]?.toUpperCase() || '?';

  return (
    <div className={`flex shrink-0 items-center justify-center overflow-hidden rounded-full bg-primary-100 font-semibold text-primary-700 ${className}`}>
      {avatarUrl ? (
        <AuthImage src={avatarUrl} alt={name || 'Аватар'} className="h-full w-full object-cover" />
      ) : (
        initial
      )}
    </div>
  );
}
