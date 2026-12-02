package com.liamyimport.beanscontrollers;

import jakarta.enterprise.context.SessionScoped;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.faces.event.AjaxBehaviorEvent;
import jakarta.inject.Named;
import java.io.IOException;
import java.io.Serializable;
import java.text.MessageFormat;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.ResourceBundle;

@Named("localeBean")
@SessionScoped
public class LocaleBean implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final String BUNDLE_NAME = "i18n.messages";

    private Locale locale = new Locale("es");

    public Locale getLocale() {
        return locale != null ? locale : new Locale("es");
    }

    public String getIdioma() {
        return getLocale().getLanguage();
    }

    public void setIdioma(String idioma) {
        String lang = ("en".equalsIgnoreCase(idioma)) ? "en" : "es";
        this.locale = new Locale(lang);
        aplicarLocaleEnVista();
    }

    public void onIdiomaChangeAjax() {
        aplicarLocaleEnVista();
        redireccionarVistaActual();
    }

    public void onIdiomaChange(AjaxBehaviorEvent event) {
        aplicarLocaleEnVista();
        redireccionarVistaActual();
    }

    public void cambiarIdioma(String idioma) {
        setIdioma(idioma);
        redireccionarVistaActual();
    }

    private void aplicarLocaleEnVista() {
        FacesContext fc = FacesContext.getCurrentInstance();
        if (fc != null && fc.getViewRoot() != null) {
            fc.getViewRoot().setLocale(getLocale());
        }
    }

    private void redireccionarVistaActual() {
        FacesContext fc = FacesContext.getCurrentInstance();
        if (fc == null) {
            return;
        }
        ExternalContext ec = fc.getExternalContext();
        String viewId = (fc.getViewRoot() != null) ? fc.getViewRoot().getViewId() : null;
        if (viewId != null) {
            try {
                String url = ec.getRequestContextPath() + viewId + "?faces-redirect=true";
                ec.redirect(url);
                fc.responseComplete();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    public String getMensaje(String key, Object... params) {
        if (key == null) {
            return "";
        }
        try {
            ClassLoader cl = Thread.currentThread().getContextClassLoader();
            ResourceBundle bundle = ResourceBundle.getBundle(
                    BUNDLE_NAME,
                    getLocale(),
                    cl != null ? cl : LocaleBean.class.getClassLoader()
            );
            String value = bundle.getString(key);
            if (params != null && params.length > 0) {
                return MessageFormat.format(value, params);
            }
            return value;
        } catch (MissingResourceException ex) {
            return "?" + key + "?";
        }
    }
}