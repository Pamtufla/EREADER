package com.ebookreader.reader

import android.view.ActionMode
import org.readium.r2.navigator.epub.EpubNavigatorFragment

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidViewBinding
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.compose.foundation.layout.fillMaxSize
import com.ebookreader.databinding.EpubNavigatorHostBinding
import com.ebookreader.databinding.PdfNavigatorHostBinding
import org.readium.adapter.pdfium.navigator.PdfiumEngineProvider
import org.readium.r2.navigator.Navigator
import org.readium.r2.navigator.epub.EpubNavigatorFactory
import org.readium.r2.navigator.pdf.PdfNavigatorFactory
import org.readium.r2.shared.publication.Locator
import org.readium.r2.shared.publication.Publication

/**
 * Los navegadores de Readium son Fragments. Se alojan en Compose con AndroidViewBinding
 * (método documentado por Android) tras fijar la FragmentFactory de Readium en la Activity.
 */
@Composable
fun EpubNavigatorHost(
    publication: Publication,
    initialLocator: Locator?,
    selectionCallback: ActionMode.Callback,
    onNavigator: (Navigator) -> Unit,
) {
    val activity = LocalContext.current as FragmentActivity
    remember(publication) {
        activity.supportFragmentManager.fragmentFactory =
            EpubNavigatorFactory(publication).createFragmentFactory(
                initialLocator = initialLocator,
                configuration = EpubNavigatorFragment.Configuration(selectionActionModeCallback = selectionCallback),
            )
        true
    }
    AndroidViewBinding(EpubNavigatorHostBinding::inflate, Modifier.fillMaxSize()) {
        val fragment: Fragment = navigatorContainer.getFragment()
        (fragment as? Navigator)?.let(onNavigator)
    }
}

@Composable
fun PdfNavigatorHost(
    publication: Publication,
    initialLocator: Locator?,
    onNavigator: (Navigator) -> Unit,
) {
    val activity = LocalContext.current as FragmentActivity
    remember(publication) {
        activity.supportFragmentManager.fragmentFactory =
            PdfNavigatorFactory(
                publication = publication,
                pdfEngineProvider = PdfiumEngineProvider(),
            ).createFragmentFactory(initialLocator = initialLocator)
        true
    }
    AndroidViewBinding(PdfNavigatorHostBinding::inflate, Modifier.fillMaxSize()) {
        val fragment: Fragment = navigatorContainer.getFragment()
        (fragment as? Navigator)?.let(onNavigator)
    }
}
