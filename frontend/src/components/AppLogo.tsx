import { Mail, UserRound } from 'lucide-react';
import { cn } from '@/lib/utils';

interface AppLogoProps {
  className?: string;
  iconClassName?: string;
}

export default function AppLogo({ className, iconClassName }: AppLogoProps) {
  return (
    <div className={cn('flex items-center gap-3', className)}>
      <div className={cn('flex h-10 w-10 items-center justify-center rounded-2xl bg-primary-600 text-white shadow-sm', iconClassName)}>
        <div className="relative">
          <UserRound size={24} />
          <Mail size={13} className="absolute -right-2 -top-1 rounded-sm bg-primary-600" />
        </div>
      </div>
      <span className="font-bold text-primary-700">Веб-мессенджер</span>
    </div>
  );
}
