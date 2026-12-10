/// ARCHIVO: src/components/ui/SelectPremium.jsx ///
import React, { useState, useRef, useEffect } from 'react';
import { ChevronDown } from 'lucide-react';
import styles from './SelectPremium.module.css';

const SelectPremium = ({ opciones, value, onChange, placeholder = "Seleccionar..." }) => {
    const [isOpen, setIsOpen] = useState(false);
    const dropdownRef = useRef(null);

    // Encuentra la etiqueta de la opción seleccionada
    const opcionSeleccionada = opciones.find(opt => opt.value === value);

    // Cierra el menú si haces clic fuera de él
    useEffect(() => {
        const handleClickOutside = (event) => {
            if (dropdownRef.current && !dropdownRef.current.contains(event.target)) {
                setIsOpen(false);
            }
        };
        document.addEventListener('mousedown', handleClickOutside);
        return () => document.removeEventListener('mousedown', handleClickOutside);
    }, []);

    const handleSelect = (opcionValue) => {

        onChange({ target: { value: opcionValue, name: 'select-premium' } });
        setIsOpen(false);
    };

    return (
        <div className={styles.selectContainer} ref={dropdownRef}>
            <div
                className={`${styles.selectTrigger} ${isOpen ? styles.triggerActive : ''}`}
                onClick={() => setIsOpen(!isOpen)}
            >
                <span>{opcionSeleccionada ? opcionSeleccionada.label : placeholder}</span>
                <ChevronDown
                    size={16}
                    className={`${styles.icon} ${isOpen ? styles.iconRotated : ''}`}
                />
            </div>

            {isOpen && (
                <div className={styles.optionsDropdown}>
                    <ul className={styles.optionsList}>
                        {opciones.map((opcion) => (
                            <li
                                key={opcion.value}
                                className={`${styles.optionItem} ${opcion.value === value ? styles.optionSelected : ''}`}
                                onClick={() => handleSelect(opcion.value)}
                            >
                                {opcion.label}
                            </li>
                        ))}
                    </ul>
                </div>
            )}
        </div>
    );
};

export default SelectPremium;