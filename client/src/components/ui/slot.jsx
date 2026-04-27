import React from 'react';

import { cn } from './utils.jsx';

const Slot = React.forwardRef(({ children, className, ...props }, ref) => {
  if (!React.isValidElement(children)) {
    return null;
  }

  return React.cloneElement(children, {
    ...props,
    ...children.props,
    ref,
    className: cn(className, children.props.className),
  });
});
Slot.displayName = 'Slot';

export { Slot };
