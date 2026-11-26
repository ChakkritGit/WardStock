package com.thanes.wardstock.screens.report

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.Environment
import android.os.ParcelFileDescriptor
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.toColorInt
import androidx.navigation.NavHostController
import com.thanes.wardstock.R
import com.thanes.wardstock.data.models.InventoryMinMax
import com.thanes.wardstock.data.repositories.ApiRepository
import com.thanes.wardstock.ui.designsystem.components.WsAnimatedCounter
import com.thanes.wardstock.ui.designsystem.components.WsButton
import com.thanes.wardstock.ui.designsystem.components.WsButtonSize
import com.thanes.wardstock.ui.designsystem.components.WsCard
import com.thanes.wardstock.ui.designsystem.components.WsEmptyState
import com.thanes.wardstock.ui.designsystem.components.WsErrorState
import com.thanes.wardstock.ui.designsystem.components.WsLoadingSkeleton
import com.thanes.wardstock.ui.designsystem.components.WsScaffold
import com.thanes.wardstock.ui.designsystem.components.WsSegmentedTabs
import com.thanes.wardstock.ui.designsystem.components.WsSkeletonBox
import com.thanes.wardstock.ui.designsystem.components.WsStatusBadge
import com.thanes.wardstock.ui.designsystem.components.WsTopBar
import com.thanes.wardstock.ui.designsystem.components.rememberWsMessenger
import com.thanes.wardstock.ui.theme.WsTheme
import com.thanes.wardstock.ui.theme.WsTone
import com.thanes.wardstock.utils.errorMessage
import com.thanes.wardstock.utils.parseExceptionMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID.randomUUID

@Composable
fun ReportMinMax(navController: NavHostController) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var canClick by remember { mutableStateOf(true) }
  var inventoryListState by remember { mutableStateOf<List<InventoryMinMax>>(emptyList()) }
  var pdfFile by remember { mutableStateOf<File?>(null) }
  var isLoading by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf("") }
  var loadFailed by remember { mutableStateOf(false) }
  var tabIndex by remember { mutableIntStateOf(0) }
  val messenger = rememberWsMessenger()
  val motion = WsTheme.motion

  fun generatePdf(data: List<InventoryMinMax>?): File {
    val pdfDocument = PdfDocument()
    val pageWidth = 595f
    val pageHeight = 842f
    val margin = 40f
    val tableWidth = 515f
    val rowHeight = 35f
    val headerHeight = 40f
    val colWidths = floatArrayOf(100f, 250f, 80f, 85f)

    val ibmBold = ResourcesCompat.getFont(context, R.font.ibmpiexsansthailooped_bold)
    val ibmNormal = ResourcesCompat.getFont(context, R.font.ibmpiexsansthailooped_regular)

    var currentPageNumber = 1
    var pageInfo =
      PdfDocument.PageInfo.Builder(pageWidth.toInt(), pageHeight.toInt(), currentPageNumber)
        .create()
    var page = pdfDocument.startPage(pageInfo)
    var canvas = page.canvas
    val paint = Paint().apply {
      isAntiAlias = true
    }

    fun createNewPage() {
      pdfDocument.finishPage(page)
      currentPageNumber++
      pageInfo =
        PdfDocument.PageInfo.Builder(pageWidth.toInt(), pageHeight.toInt(), currentPageNumber)
          .create()
      page = pdfDocument.startPage(pageInfo)
      canvas = page.canvas

      paint.style = Paint.Style.FILL
      paint.color = Color.WHITE
      canvas.drawRect(0f, 0f, pageWidth, pageHeight, paint)
    }

    fun drawTableHeader(y: Float): Float {
      val headerY = y

      paint.style = Paint.Style.FILL
      paint.color = "#E3F2FD".toColorInt()
      val headerRect = RectF(margin, headerY, margin + tableWidth, headerY + headerHeight)
      canvas.drawRect(headerRect, paint)

      paint.style = Paint.Style.STROKE
      paint.strokeWidth = 1f
      paint.color = Color.BLACK
      canvas.drawRect(headerRect, paint)

      var x = margin
      for (i in 0 until colWidths.size - 1) {
        x += colWidths[i]
        canvas.drawLine(x, headerY, x, headerY + headerHeight, paint)
      }

      paint.style = Paint.Style.FILL
      paint.color = "#1976D2".toColorInt()
      paint.textSize = 12f
      paint.typeface = Typeface.create(ibmBold, Typeface.BOLD)

      val headers = arrayOf(
        context.getString(R.string.position),
        context.getString(R.string.drug_name),
        context.getString(R.string.quantity),
        context.getString(R.string.pdf_min_max)
      )
      x = margin
      for (i in headers.indices) {
        val textX = x + (colWidths[i] - paint.measureText(headers[i])) / 2
        canvas.drawText(headers[i], textX, headerY + headerHeight / 2 + 4f, paint)
        x += colWidths[i]
      }

      return headerY + headerHeight
    }

    paint.style = Paint.Style.FILL
    paint.color = Color.WHITE
    canvas.drawRect(0f, 0f, pageWidth, pageHeight, paint)

    var y = 60f

    paint.textSize = 18f
    paint.typeface = Typeface.create(ibmBold, Typeface.BOLD)
    paint.color = Color.BLACK
    canvas.drawText("📊 รายงานช่องยา (Inventory Report)", margin + 100f, y, paint)
    y += 50f

    y = drawTableHeader(y)

    paint.textSize = 10f
    paint.typeface = Typeface.create(ibmNormal, Typeface.NORMAL)

    data?.forEachIndexed { index, item ->
      if (y + rowHeight + 100f > pageHeight - margin) {
        createNewPage()
        y = 60f

        paint.textSize = 18f
        paint.typeface = Typeface.create(ibmBold, Typeface.BOLD)
        paint.color = Color.BLACK
        canvas.drawText(
          "📊 รายงานช่องยา (Inventory Report) - หน้า $currentPageNumber",
          margin + 50f,
          y,
          paint
        )
        y += 50f

        y = drawTableHeader(y)

        paint.textSize = 10f
        paint.typeface = Typeface.create(ibmNormal, Typeface.NORMAL)
      }

      if (index % 2 == 0) {
        paint.style = Paint.Style.FILL
        paint.color = "#F8F9FA".toColorInt()
        val rowRect = RectF(margin, y, margin + tableWidth, y + rowHeight)
        canvas.drawRect(rowRect, paint)
      }

      paint.style = Paint.Style.STROKE
      paint.strokeWidth = 1f
      paint.color = Color.BLACK
      val rowRect = RectF(margin, y, margin + tableWidth, y + rowHeight)
      canvas.drawRect(rowRect, paint)

      var x = margin
      for (i in 0 until colWidths.size - 1) {
        x += colWidths[i]
        canvas.drawLine(x, y, x, y + rowHeight, paint)
      }

      paint.style = Paint.Style.FILL
      paint.color = Color.BLACK
      x = margin

      val centerY = y + rowHeight / 2 + 4f

      val posText = item.inventoryPosition.toString()
      canvas.drawText(posText, x + (colWidths[0] - paint.measureText(posText)) / 2, centerY, paint)
      x += colWidths[0]

      val drugName = item.drugName.let { if (it.length > 30) it.take(27) + "..." else it }
      canvas.drawText(drugName, x + 5f, centerY, paint)
      x += colWidths[1]

      val qtyText = item.inventoryQty.toString()
      canvas.drawText(qtyText, x + (colWidths[2] - paint.measureText(qtyText)) / 2, centerY, paint)
      x += colWidths[2]

      val minMaxText = "${item.inventoryMin}/${item.inventoryMAX}"
      canvas.drawText(
        minMaxText,
        x + (colWidths[3] - paint.measureText(minMaxText)) / 2,
        centerY,
        paint
      )

      y += rowHeight
    }

    y += 30f

    if (y + 80f > pageHeight - margin) {
      createNewPage()
      y = 60f
    }

    paint.textSize = 12f
    paint.typeface = Typeface.create(ibmBold, Typeface.BOLD)
    paint.color = "#1976D2".toColorInt()
    canvas.drawText("📋 ${context.getString(R.string.summary)}:", margin, y, paint)
    y += 20f

    paint.textSize = 10f
    paint.typeface = Typeface.create(ibmNormal, Typeface.NORMAL)
    paint.color = Color.BLACK
    canvas.drawText("${context.getString(R.string.total)}: ${data?.size ?: 0}", margin + 20f, y, paint)
    y += 15f

    val totalQty = data?.sumOf { it.inventoryQty } ?: 0
    canvas.drawText("${context.getString(R.string.total_quantity)}: $totalQty", margin + 20f, y, paint)
    y += 15f

    val currentDate = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
    canvas.drawText("${context.getString(R.string.generated)}: $currentDate", margin + 20f, y, paint)

    paint.style = Paint.Style.STROKE
    paint.strokeWidth = 2f
    paint.color = "#1976D2".toColorInt()
    val reportRect = RectF(20f, 20f, pageWidth - 20f, y + 30f)
    canvas.drawRect(reportRect, paint)

    pdfDocument.finishPage(page)

    val file = File(
      context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS),
      "inventory_report_${randomUUID()}.pdf"
    )
    pdfDocument.writeTo(FileOutputStream(file))
    pdfDocument.close()

    return file
  }

  fun fetchAndGeneratePdf() {
    errorMessage = ""
    loadFailed = false
    isLoading = true

    scope.launch {
      try {
        val response = ApiRepository.getReportAlertMinMax()
        if (response.isSuccessful) {
          inventoryListState = response.body()?.data ?: emptyList()
          pdfFile = generatePdf(response.body()?.data ?: emptyList())
        } else {
          val message = response.errorMessage()
          errorMessage = message
          loadFailed = true
        }
      } catch (e: Exception) {
        errorMessage = parseExceptionMessage(e)
        loadFailed = true
      } finally {
        isLoading = false
      }
    }
  }

  fun openPdfWithIntent(context: Context, file: File) {
    val uri = FileProvider.getUriForFile(
      context,
      "${context.packageName}.provider",
      file
    )

    val intent = Intent(Intent.ACTION_VIEW).apply {
      setDataAndType(uri, "application/pdf")
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
  }

  LaunchedEffect(errorMessage) {
    if (errorMessage.isNotEmpty()) {
      messenger.error(errorMessage)
      errorMessage = ""
    }
  }

  LaunchedEffect(inventoryListState) {
    if (inventoryListState.isEmpty()) {
      fetchAndGeneratePdf()
    }
  }

  val rows = remember(inventoryListState) {
    inventoryListState.map { MinMaxRow(it, minMaxStatusOf(it)) }
  }

  WsScaffold(
    messenger = messenger,
    topBar = {
      WsTopBar(
        title = stringResource(R.string.min_max),
        onBack = {
          if (canClick) {
            canClick = false
            navController.popBackStack()
          }
        }
      )
    },
    bottomBar = {
      if (pdfFile != null) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(
              horizontal = WsTheme.spacing.screenHorizontal,
              vertical = WsTheme.spacing.sm
            )
        ) {
          WsButton(
            text = stringResource(R.string.ui4_report_open_pdf),
            onClick = { pdfFile?.let { openPdfWithIntent(context, it) } },
            size = WsButtonSize.Large,
            leadingIcon = ImageVector.vectorResource(R.drawable.picture_as_pdf_24px),
            fullWidth = true
          )
        }
      }
    }
  ) { innerPadding ->
    AnimatedContent(
      targetState = when {
        isLoading -> ReportState.Loading
        loadFailed && inventoryListState.isEmpty() -> ReportState.Failed
        pdfFile != null -> ReportState.Content
        else -> ReportState.Empty
      },
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      transitionSpec = {
        fadeIn(motion.medium()) togetherWith fadeOut(motion.short())
      },
      label = "reportMinMaxState"
    ) { state ->
      when (state) {
        ReportState.Loading -> WsLoadingSkeleton(
          modifier = Modifier.padding(WsTheme.spacing.screenHorizontal),
          count = 8
        )

        ReportState.Failed -> WsErrorState(onRetry = { fetchAndGeneratePdf() })

        ReportState.Empty -> WsEmptyState(title = stringResource(R.string.empty_data))

        ReportState.Content -> Column(modifier = Modifier.fillMaxSize()) {
          WsSegmentedTabs(
            options = listOf(
              stringResource(R.string.ui4_report_table),
              stringResource(R.string.ui4_report_pdf)
            ),
            selectedIndex = tabIndex,
            onSelectedChange = { tabIndex = it },
            modifier = Modifier.padding(
              horizontal = WsTheme.spacing.screenHorizontal,
              vertical = WsTheme.spacing.sm
            )
          )
          AnimatedContent(
            targetState = tabIndex,
            modifier = Modifier.weight(1f),
            transitionSpec = {
              fadeIn(motion.medium()) togetherWith fadeOut(motion.short())
            },
            label = "reportMinMaxTab"
          ) { tab ->
            if (tab == 0) {
              MinMaxTable(rows)
            } else {
              pdfFile?.let { PdfLazyViewer(it) }
            }
          }
        }
      }
    }
  }
}

private enum class ReportState { Loading, Failed, Empty, Content }

private enum class MinMaxStatus { Below, Above, Within }

private class MinMaxRow(val item: InventoryMinMax, val status: MinMaxStatus)

private fun minMaxStatusOf(item: InventoryMinMax): MinMaxStatus = when {
  item.inventoryQty < item.inventoryMin -> MinMaxStatus.Below
  item.inventoryQty > item.inventoryMAX -> MinMaxStatus.Above
  else -> MinMaxStatus.Within
}

private val ColPosition = 80.dp
private val ColQty = 88.dp
private val ColMinMax = 120.dp
private val ColStatus = 184.dp

@Composable
private fun MinMaxTable(rows: List<MinMaxRow>) {
  val below = remember(rows) { rows.count { it.status == MinMaxStatus.Below } }
  val above = remember(rows) { rows.count { it.status == MinMaxStatus.Above } }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(
      start = WsTheme.spacing.screenHorizontal,
      end = WsTheme.spacing.screenHorizontal,
      bottom = WsTheme.spacing.lg
    ),
    verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.xxs)
  ) {
    item(key = "summary") {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = WsTheme.spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.sm)
      ) {
        SummaryChip(
          label = stringResource(R.string.total),
          count = rows.size,
          tone = WsTone.Info,
          modifier = Modifier.weight(1f)
        )
        SummaryChip(
          label = stringResource(R.string.ui4_report_below_min),
          count = below,
          tone = WsTone.Danger,
          modifier = Modifier.weight(1f)
        )
        SummaryChip(
          label = stringResource(R.string.ui4_report_above_max),
          count = above,
          tone = WsTone.Warning,
          modifier = Modifier.weight(1f)
        )
      }
    }

    stickyHeader(key = "header") { TableHeader() }

    items(items = rows, key = { it.item.inventoryId }) { row ->
      TableRow(row, modifier = Modifier.animateItem())
    }
  }
}

@Composable
private fun SummaryChip(
  label: String,
  count: Int,
  tone: WsTone,
  modifier: Modifier = Modifier
) {
  val colors = WsTheme.colors
  Row(
    modifier = modifier
      .background(colors.container(tone), WsTheme.shapes.card)
      .padding(horizontal = WsTheme.spacing.md, vertical = WsTheme.spacing.sm),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.sm)
  ) {
    WsAnimatedCounter(
      count = count,
      style = WsTheme.typography.numeralMedium,
      color = colors.onContainer(tone)
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      color = colors.onContainer(tone),
      maxLines = 2,
      overflow = TextOverflow.Ellipsis
    )
  }
}

@Composable
private fun TableHeader() {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .background(MaterialTheme.colorScheme.secondaryContainer, WsTheme.shapes.small)
      .padding(horizontal = WsTheme.spacing.md, vertical = WsTheme.spacing.sm),
    verticalAlignment = Alignment.CenterVertically
  ) {
    HeaderCell(stringResource(R.string.position), Modifier.width(ColPosition), TextAlign.Center)
    HeaderCell(stringResource(R.string.drug_name), Modifier.weight(1f), TextAlign.Start)
    HeaderCell(stringResource(R.string.quantity), Modifier.width(ColQty), TextAlign.Center)
    HeaderCell(stringResource(R.string.pdf_min_max), Modifier.width(ColMinMax), TextAlign.Center)
    HeaderCell(stringResource(R.string.ui4_report_status), Modifier.width(ColStatus), TextAlign.Center)
  }
}

@Composable
private fun HeaderCell(text: String, modifier: Modifier, align: TextAlign) {
  Text(
    text = text,
    modifier = modifier,
    style = MaterialTheme.typography.labelLarge,
    color = MaterialTheme.colorScheme.onSecondaryContainer,
    textAlign = align,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis
  )
}

@Composable
private fun TableRow(row: MinMaxRow, modifier: Modifier = Modifier) {
  val item = row.item
  val tone = when (row.status) {
    MinMaxStatus.Below -> WsTone.Danger
    MinMaxStatus.Above -> WsTone.Warning
    MinMaxStatus.Within -> WsTone.Success
  }
  val statusText = when (row.status) {
    MinMaxStatus.Below -> stringResource(R.string.ui4_report_below_min)
    MinMaxStatus.Above -> stringResource(R.string.ui4_report_above_max)
    MinMaxStatus.Within -> stringResource(R.string.ui4_report_within)
  }

  WsCard(
    modifier = modifier.fillMaxWidth(),
    contentPadding = PaddingValues(
      horizontal = WsTheme.spacing.md,
      vertical = WsTheme.spacing.sm
    ),
    shape = WsTheme.shapes.small
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .height(WsTheme.spacing.touchMin - WsTheme.spacing.sm),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = item.inventoryPosition.toString(),
        modifier = Modifier.width(ColPosition),
        style = MaterialTheme.typography.titleSmall,
        color = WsTheme.colors.brand,
        textAlign = TextAlign.Center
      )
      Text(
        text = item.drugName,
        modifier = Modifier.weight(1f),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
      )
      Text(
        text = item.inventoryQty.toString(),
        modifier = Modifier.width(ColQty),
        style = MaterialTheme.typography.titleSmall,
        color = WsTheme.colors.text(tone),
        textAlign = TextAlign.Center
      )
      Text(
        text = "${item.inventoryMin} / ${item.inventoryMAX}",
        modifier = Modifier.width(ColMinMax),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
      )
      Box(modifier = Modifier.width(ColStatus), contentAlignment = Alignment.Center) {
        WsStatusBadge(text = statusText, tone = tone, dot = true)
      }
    }
  }
}

@Composable
fun PdfLazyViewer(pdfFile: File) {
  var pageCount by remember { mutableIntStateOf(0) }
  var currentPage by remember { mutableIntStateOf(0) }

  val pdfRenderer by remember {
    mutableStateOf(createPdfRenderer(pdfFile))
  }

  DisposableEffect(pdfRenderer) {
    onDispose {
      pdfRenderer?.close()
    }
  }

  LaunchedEffect(pdfRenderer) {
    pageCount = pdfRenderer?.pageCount ?: 0
  }

  Box(modifier = Modifier.fillMaxSize()) {
    if (pdfRenderer == null || pageCount == 0) {
      WsLoadingSkeleton(modifier = Modifier.padding(WsTheme.spacing.md), count = 3)
    } else {
      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .background(MaterialTheme.colorScheme.background)
      ) {
        items(pageCount) { index ->
          pdfRenderer?.let { renderer ->
            PdfPageItem(renderer, index) { visibleIndex ->
              currentPage = visibleIndex + 1
            }
          }
        }
      }

      Box(
        modifier = Modifier
          .align(Alignment.TopEnd)
          .padding(WsTheme.spacing.sm)
          .background(
            MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.8f),
            shape = WsTheme.shapes.small
          )
          .padding(horizontal = WsTheme.spacing.sm, vertical = WsTheme.spacing.xxs)
      ) {
        Text(
          text = "${stringResource(R.string.pages)} $currentPage / $pageCount",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.inverseOnSurface
        )
      }
    }
  }
}

fun createPdfRenderer(file: File): PdfRenderer? {
  return try {
    val fileDescriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    PdfRenderer(fileDescriptor)
  } catch (e: Exception) {
    e.printStackTrace()
    null
  }
}

@Composable
fun PdfPageItem(
  pdfRenderer: PdfRenderer,
  pageIndex: Int,
  onVisible: (Int) -> Unit
) {
  var bitmap by remember { mutableStateOf<Bitmap?>(null) }

  var scale by remember { mutableFloatStateOf(1f) }
  var offsetX by remember { mutableFloatStateOf(0f) }
  var offsetY by remember { mutableFloatStateOf(0f) }

  val gestureModifier = Modifier.pointerInput(scale) {
    detectTapGestures(
      onDoubleTap = {
        scale = 1f
        offsetX = 0f
        offsetY = 0f
      }
    )
  }

  val transformableState = rememberTransformableState { zoomChange, offsetChange, _ ->
    scale = (scale * zoomChange).coerceIn(1f, 5f)
    offsetX += offsetChange.x
    offsetY += offsetChange.y
  }

  LaunchedEffect(pageIndex) {
    withContext(Dispatchers.IO) {
      val page = pdfRenderer.openPage(pageIndex)
      val scale = 5f
      val width = (page.width * scale).toInt()
      val height = (page.height * scale).toInt()
      val bmp = createBitmap(width, height)
      val renderRect = android.graphics.Rect(0, 0, width, height)
      page.render(bmp, renderRect, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
      page.close()
      bitmap = bmp
    }
  }

  LaunchedEffect(Unit) {
    onVisible(pageIndex)
  }

  val currentBitmap = bitmap
  if (currentBitmap == null) {
    WsSkeletonBox(
      modifier = Modifier
        .fillMaxWidth()
        .padding(WsTheme.spacing.sm)
        .height(300.dp),
      shape = WsTheme.shapes.small
    )
  } else {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = WsTheme.spacing.xs, horizontal = WsTheme.spacing.xs)
        .clip(WsTheme.shapes.small)
        .graphicsLayer(
          scaleX = scale,
          scaleY = scale,
          translationX = offsetX,
          translationY = offsetY
        )
        .then(gestureModifier)
        .transformable(transformableState)
    ) {
      Image(
        bitmap = currentBitmap.asImageBitmap(),
        contentDescription = "Page $pageIndex",
        modifier = Modifier
          .fillMaxWidth()
      )
    }
  }
}
