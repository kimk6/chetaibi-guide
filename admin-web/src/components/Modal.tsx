import { useEffect, useRef, type ReactNode } from 'react';

interface ModalProps {
  open: boolean;
  titleId?: string;
  title: string;
  onClose: () => void;
  children: ReactNode;
}

export function Modal({ open, titleId = 'app-dialog-title', title, onClose, children }: ModalProps) {
  const dialogRef = useRef<HTMLDialogElement>(null);

  useEffect(() => {
    const el = dialogRef.current;
    if (!el) return;
    if (open && !el.open) {
      el.showModal();
    } else if (!open && el.open) {
      el.close();
      el.returnValue = '';
    }
  }, [open]);

  return (
    <dialog
      ref={dialogRef}
      className="app-dialog"
      aria-labelledby={titleId}
      onClose={(e) => {
        e.currentTarget.returnValue = '';
        if (open) onClose();
      }}
      onCancel={(e) => {
        e.preventDefault();
        onClose();
      }}
    >
      <div className="dialog-header">
        <h1 id={titleId} className="dialog-title">{title}</h1>
        <button type="button" className="btn-icon" onClick={onClose} aria-label="Close">×</button>
      </div>
      <div className="dialog-body">{children}</div>
    </dialog>
  );
}
